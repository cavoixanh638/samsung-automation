package vn.samsungautomation
object ObservationLogic {
    fun changed(previous:Boolean?,current:Boolean):Boolean=previous!=null && previous!=current
    fun nextElapsed(now:Long,existing:Long,minutes:Int,reset:Boolean):Long {
        require(minutes in 1..1440)
        return if(reset || existing<=now || existing-now>minutes*60000L)now+minutes*60000L else existing
    }
}
