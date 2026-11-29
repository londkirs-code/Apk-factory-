package com.londkirs.barcodia.legacy

import com.google.zxing.common.BitMatrix
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.util.Locale

object Exports {
    private inline fun runs(matrix: BitMatrix, draw: (Int,Int,Int)->Unit) {
        for(y in 0 until matrix.height) {
            var x=0
            while(x<matrix.width) {
                if(!matrix[x,y]) { x++; continue }
                val start=x++
                while(x<matrix.width && matrix[x,y]) x++
                draw(start,y,x-start)
            }
        }
    }
    fun svg(m:BitMatrix,out:OutputStream) {
        val w=out.bufferedWriter(Charsets.UTF_8)
        w.write("<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 ${m.width} ${m.height}' shape-rendering='crispEdges'><rect width='100%' height='100%' fill='white'/><path d='")
        runs(m) { x,y,n -> w.write("M$x ${y}h${n}v1h-${n}z") }
        w.write("'/></svg>"); w.flush()
    }
    fun pdf(m:BitMatrix,out:OutputStream) {
        val data=ByteArrayOutputStream()
        fun put(s:String) { data.write(s.toByteArray(Charsets.US_ASCII)) }
        val offsets=ArrayList<Int>()
        fun obj(s:String) { offsets.add(data.size()); put("${offsets.size} 0 obj\n$s\nendobj\n") }
        put("%PDF-1.4\n")
        obj("<< /Type /Catalog /Pages 2 0 R >>")
        obj("<< /Type /Pages /Count 1 /Kids [3 0 R] >>")
        obj("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${m.width} ${m.height}] /Resources << >> /Contents 4 0 R >>")
        val stream=buildString { runs(m) { x,y,n -> append("$x ${m.height-1-y} $n 1 re f\n") } }
        obj("<< /Length ${stream.length} >>\nstream\n${stream}endstream")
        val start=data.size()
        put("xref\n0 5\n0000000000 65535 f \n")
        offsets.forEach { put(String.format(Locale.US,"%010d 00000 n \n",it)) }
        put("trailer\n<< /Size 5 /Root 1 0 R >>\nstartxref\n$start\n%%EOF\n")
        data.writeTo(out)
    }
}
