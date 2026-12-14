package com.example.game.shaders

import android.opengl.GLES20
import android.util.Log

class ShaderProgram(vertexCode: String, fragmentCode: String, label: String) {
    val programId: Int

    init {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexCode, "$label-VS")
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentCode, "$label-FS")
        programId = GLES20.glCreateProgram().also { prog ->
            GLES20.glAttachShader(prog, vs)
            GLES20.glAttachShader(prog, fs)
            GLES20.glLinkProgram(prog)
            val linkStatus = IntArray(1)
            GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linkStatus, 0)
            if (linkStatus[0] == 0) {
                val info = GLES20.glGetProgramInfoLog(prog)
                Log.e("ShaderProgram", "Link failed for $label: $info")
                GLES20.glDeleteProgram(prog)
            }
            GLES20.glDeleteShader(vs)
            GLES20.glDeleteShader(fs)
        }
    }

    fun use() {
        GLES20.glUseProgram(programId)
    }

    fun attrib(name: String): Int = GLES20.glGetAttribLocation(programId, name)
    fun uniform(name: String): Int = GLES20.glGetUniformLocation(programId, name)

    companion object {
        private fun compileShader(type: Int, code: String, label: String): Int {
            val shader = GLES20.glCreateShader(type)
            GLES20.glShaderSource(shader, code)
            GLES20.glCompileShader(shader)
            val compiled = IntArray(1)
            GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
            if (compiled[0] == 0) {
                val info = GLES20.glGetShaderInfoLog(shader)
                Log.e("ShaderProgram", "Compile failed for $label: $info")
                GLES20.glDeleteShader(shader)
                return 0
            }
            return shader
        }
    }
}
