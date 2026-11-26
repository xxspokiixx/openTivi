#version 100
// Vertex shader for all Anime4K passes: fullscreen quad, texture coords 0..1.
// Same convention as androidx.media3 demo vertex_shader_copy_es2.glsl (Apache-2.0).

attribute vec4 aFramePosition;
varying vec2 vTexSamplingCoord;
void main() {
  gl_Position = aFramePosition;
  vTexSamplingCoord = vec2(aFramePosition.x * 0.5 + 0.5, aFramePosition.y * 0.5 + 0.5);
}
