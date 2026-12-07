/* Copyright 2026 mcopt-shade contributors.
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy at https://www.apache.org/licenses/LICENSE-2.0
 * Unless required by applicable law or agreed to in writing, software distributed
 * under the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR
 * CONDITIONS OF ANY KIND, either express or implied. See the License for details.
 */
package mcopt.metal.shade;

/** Sprite-local material filtering shared by the labPBR atlas and its standalone tests. */
public final class PbrPixels {
	private PbrPixels() {}
	/** Sprite-local mips avoid bleeding. Decode emission's 255 sentinel before filtering. */
	public static int[] mip(int[] p, int w, int h, boolean normal) {
		int nw = Math.max(1, w / 2), nh = Math.max(1, h / 2);
		int[] out = new int[nw * nh];
		for (int y = 0; y < nh; y++) for (int x = 0; x < nw; x++) {
			int[] sum = new int[4];
			double sx = 0, sy = 0, sz = 0;
			for (int yy = 0; yy < 2; yy++) for (int xx = 0; xx < 2; xx++) {
				int v = p[Math.min(h-1, y*2+yy)*w + Math.min(w-1, x*2+xx)];
				if (normal) {
					double nx = (v & 255)/127.5-1, ny = ((v>>>8)&255)/127.5-1;
					sx += nx; sy += ny; sz += Math.sqrt(Math.max(0,1-nx*nx-ny*ny));
				}
				for (int c = 0; c < 4; c++) { int q = (v >>> (c*8)) & 255;
					sum[c] += q; }
			}
			int r = (sum[0]+2)/4, g = (sum[1]+2)/4, b = (sum[2]+2)/4, a = (sum[3]+2)/4;
			if (normal) {
				double len = Math.sqrt(sx*sx+sy*sy+sz*sz);
				if (len > 1e-8) { r = (int)Math.round((sx/len+1)*127.5); g = (int)Math.round((sy/len+1)*127.5); }
			} else {
				// G >= 230 is a material ID, not a scalar F0: keep the nearest material's category at boundaries.
				int first = (p[Math.min(h-1,y*2)*w + Math.min(w-1,x*2)] >>> 8) & 255;
				if (first >= 230 || g >= 230) g = first;

			}
			out[y*nw+x] = r | (g<<8) | (b<<16) | (a<<24);
		}
		return out;
	}
}
