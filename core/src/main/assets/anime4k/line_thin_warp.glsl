#version 100
// Line-thinning warp derived from Anime4K v3.2 Thin-(Fast) warp pass (bloc97, MIT —
// see LICENSE in this folder). Simplification vs upstream: the smoothed half-res
// gradient field (sobel -> gaussian -> kernel passes) is replaced by an inline local
// gradient; the warp direction/strength math and STRENGTH 0.6 / ITERATIONS 1 match.

precision highp float;
uniform sampler2D uTexSampler;
uniform vec2 uTexelSize;
varying vec2 vTexSamplingCoord;

float getLuma(vec4 rgba) {
  return dot(vec4(0.299, 0.587, 0.114, 0.0), rgba);
}

void main() {
  vec2 d = uTexelSize;
  const float STRENGTH = 0.6;

  // Local luminance gradient (upstream kernel-X/Y sampling: half-texel offsets).
  float l = getLuma(texture2D(uTexSampler, vTexSamplingCoord + vec2(-0.5, 0.0) * d));
  float c = getLuma(texture2D(uTexSampler, vTexSamplingCoord));
  float r = getLuma(texture2D(uTexSampler, vTexSamplingCoord + vec2(0.5, 0.0) * d));

  float xgrad = (-l + r);
  float ygrad = (l + c + c + r);
  vec2 dn = vec2(xgrad, ygrad);

  // Quasi-normalization for large vectors, avoids divide by zero (upstream comment).
  vec2 dd = (dn / (length(dn) + 0.01)) * d * STRENGTH;

  vec2 pos = vTexSamplingCoord - dd;
  gl_FragColor = texture2D(uTexSampler, pos);
}
