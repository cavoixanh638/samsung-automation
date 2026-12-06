package vn.samsungautomation
import org.junit.Assert.*
import org.junit.Test
class RecordSelectorTest {
    @Test fun exactEnglishRow(){assertTrue(RecordSelector.safeRow(listOf("Auto record calls","On","All calls")))}
    @Test fun exactVietnameseRow(){assertTrue(RecordSelector.safeRow(listOf("Tự động ghi âm cuộc gọi","Bật")))}
    @Test fun unrelatedSwitchRejected(){assertFalse(RecordSelector.safeRow(listOf("Auto record calls","Show notification after recording","Off")))}
    @Test fun parentSettingsListRejected(){assertFalse(RecordSelector.safeRow(listOf("Record calls","Auto record calls","Recorded calls","On")))}
    @Test fun separateDetailAccepted(){assertTrue(RecordSelector.safeDetail(listOf("Auto record calls","Off","All calls","Calls with unsaved numbers","Calls with specific numbers")))}
    @Test fun noUnrelatedSettingsInDetail(){assertFalse(RecordSelector.safeDetail(listOf("Auto record calls","On","All calls","Show notification after recording")))}
    @Test fun missingStateRejected(){assertFalse(RecordSelector.safeDetail(listOf("Auto record calls","All calls")))}
}
