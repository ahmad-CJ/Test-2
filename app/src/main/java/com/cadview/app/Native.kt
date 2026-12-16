package com.cadview.app

object Native {
    init { System.loadLibrary("cadnative") }
    /** Reads a DWG with LibreDWG and writes an in-memory-style temp DXF. Returns 0 on success. */
    external fun dwgToDxf(input: String, output: String): Int
}
