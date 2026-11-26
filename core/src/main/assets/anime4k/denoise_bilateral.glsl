#version 100
// Anime4K v3.2 Denoise-Bilateral-Mode (bloc97, MIT — see LICENSE in this folder).
// Ported to a single GLSL ES 1.00 pass: the upstream's two mpv passes (luma
// extraction + mode apply) are fused by computing neighbor luma inline.
// Constants preserved from upstream:
//   INTENSITY_SIGMA 0.1, SPATIAL_SIGMA 1.0, HISTOGRAM_REGULARIZATION 0.2,
//   INTENSITY_POWER_CURVE 1.0 -> 3x3 kernel (KERNELLEN 9).

precision highp float;
uniform sampler2D uTexSampler;
uniform vec2 uTexelSize;
varying vec2 vTexSamplingCoord;

float getLuma(vec4 rgba) {
  return dot(vec4(0.299, 0.587, 0.114, 0.0), rgba);
}

float gaussian(float x, float s, float m) {
  float scaled = (x - m) / s;
  return exp(-0.5 * scaled * scaled);
}

void main() {
  const int KERNELSIZE = 3;
  const int KERNELHALFSIZE = 1;
  const int KERNELLEN = 9;

  vec4 histogram_v[KERNELLEN];
  float histogram_l[KERNELLEN];
  float histogram_w[KERNELLEN];
  float histogram_wn[KERNELLEN];

  vec4 center = texture2D(uTexSampler, vTexSamplingCoord);
  float vc = getLuma(center);

  float is = pow(vc + 0.0001, 1.0) * 0.1;
  float ss = 1.0;

  for (int i = 0; i < KERNELLEN; i++) {
    int row = i / KERNELSIZE;
    int col = i - (row * KERNELSIZE); // GLSL ES 1.00 has no % operator
    vec2 off = vec2(float(col) - float(KERNELHALFSIZE),
                    float(row) - float(KERNELHALFSIZE));
    vec2 uv = vTexSamplingCoord + off * uTexelSize;
    histogram_v[i] = texture2D(uTexSampler, uv);
    histogram_l[i] = getLuma(histogram_v[i]);
    histogram_w[i] = gaussian(histogram_l[i], is, vc) * gaussian(length(off), ss, 0.0);
    histogram_wn[i] = 0.0;
  }

  for (int i = 0; i < KERNELLEN; i++) {
    histogram_wn[i] += gaussian(0.0, 0.2, 0.0) * histogram_w[i];
    for (int j = i + 1; j < KERNELLEN; j++) {
      float d = gaussian(histogram_l[j], 0.2, histogram_l[i]);
      histogram_wn[j] += d * histogram_w[i];
      histogram_wn[i] += d * histogram_w[j];
    }
  }

  vec4 maxv = center;
  float maxw = 0.0;
  for (int i = 0; i < KERNELLEN; i++) {
    if (histogram_wn[i] >= maxw) {
      maxw = histogram_wn[i];
      maxv = histogram_v[i];
    }
  }

  gl_FragColor = vec4(maxv.rgb, 1.0);
}
