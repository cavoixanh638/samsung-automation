package vn.samsungautomation

/** Candidate observed by user on this device/Phone version. Not a public Samsung API. */
object RecordWriteGate {
    const val KEY="record_calls_automatically_on_off"
    fun supported(manufacturer:String,model:String,sdk:Int,phone:String,telephony:String):Boolean =
        manufacturer.equals("samsung",true) && model=="SM-G780G" && sdk==33 &&
            phone=="14.7.60" && telephony=="14.5.01.56"
    fun parse(raw:String?):Boolean?=when(raw){"0"->false;"1"->true;else->null}
    fun reject(supported:Boolean,permission:Boolean,actual:Boolean?,desired:Boolean,idle:Boolean):String?=when{
        !supported->"Model hoặc phiên bản Samsung Phone chưa được xác minh; dừng."
        !permission->"Chưa có quyền sửa đổi cài đặt hệ thống."
        !idle->"Đang gọi hoặc audio không ở chế độ bình thường; dừng."
        actual==null->"Không đọc được khóa hiện có; không tạo khóa mới."
        actual==desired->"Giá trị đã đúng; cần thử đổi sang trạng thái đối lập."
        else->null
    }
}
