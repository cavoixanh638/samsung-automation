package vn.samsungautomation

import java.util.Locale

/** Strict semantic allowlist. Unknown/ambiguous One UI layouts fail closed. */
object RecordSelector {
    private fun normalize(s:String)=s.trim().lowercase(Locale.ROOT)
    private val titles=setOf("auto record calls","tự động ghi âm cuộc gọi")
    private val states=setOf("on","off","bật","tắt")
    private val modes=setOf("all calls","all numbers","calls with unsaved numbers","unsaved numbers","calls with specific numbers","specific numbers","tất cả cuộc gọi","tất cả các cuộc gọi","tất cả số","cuộc gọi từ số chưa lưu","số chưa lưu","cuộc gọi từ các số chưa lưu","cuộc gọi từ số cụ thể","số cụ thể","cuộc gọi từ các số cụ thể")
    private val detailLabels=setOf("automatically record calls","tự động ghi âm các cuộc gọi","record calls from","ghi âm cuộc gọi từ")
    private fun labels(texts:List<String>)=texts.map(::normalize).filter{it.isNotEmpty()}.toSet()
    fun safeRow(texts:List<String>):Boolean {
        val t=labels(texts)
        return t.any{it in titles} && t.all{it in titles || it in states || it in modes}
    }
    fun safeDetail(texts:List<String>):Boolean {
        val t=labels(texts)
        return t.any{it in titles} && t.any{it in states} && t.any{it in modes} &&
            t.all{it in titles || it in states || it in modes || it in detailLabels}
    }
}
