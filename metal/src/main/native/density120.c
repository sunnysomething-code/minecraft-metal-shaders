// SPDX-License-Identifier: Apache-2.0
// 1.20.1 uses doubles throughout ImprovedNoise and both octave sums. Keep the original float
// kernels in lodnoise.c separate. NEON evaluates adjacent samples, including the final odd lane.
#include <arm_neon.h>
#include <math.h>
#include <stdint.h>
#pragma clang fp contract(off)
#pragma clang fp reassociate(off)

typedef float64x2_t PairD;
typedef struct {
	double xo, yo, zo, frequency, amplitude, factor;
	uint8_t perm[256];
} DensityOctave;
typedef struct {
	double sx, sy, divX, divY, smear, gain;
	int32_t blended, count[3];
	DensityOctave layers[];
} DensityLeaf;
_Static_assert(sizeof(DensityOctave) == 304 && sizeof(DensityLeaf) == 64, "Density ABI");

static inline PairD pairD(double x, double y) { return (PairD){x, y}; }
static inline PairD wrapD(PairD v) { return v - vrndmq_f64(v / 33554432.0 + 0.5) * 33554432.0; }
static inline PairD smoothD(PairD x) { return x * x * x * (x * (x * 6.0 - 15.0) + 10.0); }
static inline PairD mixD(PairD a, PairD b, PairD t) { return a + t * (b - a); }

static inline void cornersD(const uint8_t *perm, int x, int y, int z, uint8_t *dst) {
	for (int i = 0; i < 2; ++i) {
		int row = perm[(x + i) & 255] + y;
		for (int j = 0; j < 2; ++j) {
			int cell = perm[(row + j) & 255] + z;
			dst[i + 2*j] = perm[cell & 255] & 15;
			dst[i + 2*j + 4] = perm[(cell + 1) & 255] & 15;
		}
	}
}

static inline PairD perlinD(const DensityOctave *o, PairD x, PairD y, PairD z, double smear) {
	static const int8_t gx[16] = {1,-1,1,-1,1,-1,1,-1,0,0,0,0,1,0,-1,0};
	static const int8_t gy[16] = {1,1,-1,-1,0,0,0,0,1,-1,1,-1,1,-1,1,-1};
	static const int8_t gz[16] = {0,0,0,0,1,1,-1,-1,1,1,-1,-1,0,1,0,-1};
	double freq = o->frequency;
	PairD rawY = y * freq;
	x = wrapD(x * freq) + o->xo;
	y = wrapD(rawY) + o->yo;
	z = wrapD(z * freq) + o->zo;
	PairD ix = vrndmq_f64(x), iy = vrndmq_f64(y), iz = vrndmq_f64(z);
	uint8_t a[8], b[8];
	cornersD(o->perm, (int)ix[0], (int)iy[0], (int)iz[0], a);
	cornersD(o->perm, (int)ix[1], (int)iy[1], (int)iz[1], b);
	x -= ix;
	y -= iy;
	z -= iz;
	PairD ty = smoothD(y);
	if (smear != 0) {
		double d = smear * freq;
		PairD t = vbslq_f64(vcgeq_f64(rawY, vdupq_n_f64(0)), vminq_f64(rawY, y), y);
		y -= vrndmq_f64(t / d + (double)1.0e-7f) * d;
	}
	PairD v[8];
	#pragma clang loop unroll(full)
	for (int i = 0; i < 8; ++i) {
		v[i] = pairD(gx[a[i]], gx[b[i]]) * (x - (double)(i & 1))
			+ pairD(gy[a[i]], gy[b[i]]) * (y - (double)((i >> 1) & 1))
			+ pairD(gz[a[i]], gz[b[i]]) * (z - (double)(i >> 2));
	}
	PairD tx = smoothD(x);
	return mixD(mixD(mixD(v[0], v[1], tx), mixD(v[2], v[3], tx), ty),
		mixD(mixD(v[4], v[5], tx), mixD(v[6], v[7], tx), ty), smoothD(z));
}

static inline PairD sumD(const DensityOctave *first, int count, PairD x, PairD y, PairD z, double smear) {
	PairD out = vdupq_n_f64(0);
	for (int i = 0; i < count; ++i)
		out += first[i].amplitude * perlinD(first + i, x, y, z, smear) * first[i].factor;
	return out;
}

static inline PairD densityD(const DensityLeaf *leaf, PairD x, PairD y, PairD z) {
	x *= leaf->sx;
	y *= leaf->sy;
	z *= leaf->sx;
	const DensityOctave *first = leaf->layers, *second = first + leaf->count[0];
	if (!leaf->blended) {
		const double scale = 1.0181268882175227;
		return (sumD(first, leaf->count[0], x, y, z, 0)
			+ sumD(second, leaf->count[1], x*scale, y*scale, z*scale, 0)) * leaf->gain;
	}
	PairD t = (sumD(first, leaf->count[0], x/leaf->divX, y/leaf->divY, z/leaf->divX, leaf->smear/leaf->divY) / 10.0 + 1.0) * 0.5;
	PairD zero = vdupq_n_f64(0), one = vdupq_n_f64(1), lo = zero, hi = zero;
	if (t[0] < 1 || t[1] < 1)
		lo = vbslq_f64(vcltq_f64(t, one), sumD(second, leaf->count[1], x, y, z, leaf->smear), zero);
	if (t[0] > 0 || t[1] > 0)
		hi = vbslq_f64(vcgtq_f64(t, zero), sumD(second + leaf->count[1], leaf->count[2], x, y, z, leaf->smear), zero);
	lo /= 512.0;
	hi /= 512.0;
	return vbslq_f64(vcltq_f64(t, zero), lo, vbslq_f64(vcgtq_f64(t, one), hi, mixD(lo, hi, t))) / 128.0;
}

double mcn_density_point(const DensityLeaf *leaf, int x, int y, int z) {
	return densityD(leaf, pairD(x,x), pairD(y,y), pairD(z,z))[0];
}

void mcn_density_grid(const DensityLeaf *leaf, double *out, int nx, int ny, int nz,
	int x0, int y0, int z0, int dx, int dy, int dz) {
	for (int k = 0; k < nz; ++k) for (int i = 0; i < nx; ++i) {
		double x = x0 + (double)i * dx, z = z0 + (double)k * dz;
		for (int j = 0; j < ny; j += 2) {
			double y = y0 + (double)j * dy;
			PairD pair = densityD(leaf, pairD(x,x), pairD(y,y+dy), pairD(z,z));
			*out++ = pair[0];
			if (j + 1 < ny) *out++ = pair[1];
		}
	}
}

void mcn_density_array(const DensityLeaf *leaf, double *out, const int32_t *xyz, int count) {
	int i = 0;
	for (; i + 1 < count; i += 2, xyz += 6)
		vst1q_f64(out+i, densityD(leaf, pairD(xyz[0],xyz[3]), pairD(xyz[1],xyz[4]), pairD(xyz[2],xyz[5])));
	if (i < count) out[i] = mcn_density_point(leaf, xyz[0], xyz[1], xyz[2]);
}
