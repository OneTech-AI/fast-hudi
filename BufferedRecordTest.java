import org.apache.hudi.common.table.read.BufferedRecord;
import org.apache.hudi.common.util.Option;
import java.util.Map;
import java.util.HashMap;

/**
 * Simple test to verify BufferedRecord functionality
 */
public class BufferedRecordTest {
    public static void main(String[] args) {
        System.out.println("Testing BufferedRecord...");
        
        // Test basic functionality
        String testData = "test record";
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("key1", "value1");
        metadata.put("key2", 123);
        
        Long orderingValue = 42L;
        
        BufferedRecord<String> record = new BufferedRecord<>(
            Option.of(testData), metadata, orderingValue);
        
        // Test getters
        assert record.getRecordData().isPresent();
        assert record.getRecordData().get().equals(testData);
        assert record.getMetadata().equals(metadata);
        assert record.getCachedOrderingValue().equals(orderingValue);
        assert record.hasCachedOrderingValue();
        
        // Test without ordering value
        BufferedRecord<String> recordWithoutOrdering = new BufferedRecord<>(
            Option.of(testData), metadata);
        assert !recordWithoutOrdering.hasCachedOrderingValue();
        assert recordWithoutOrdering.getCachedOrderingValue() == null;
        
        // Test empty record data
        BufferedRecord<String> emptyRecord = new BufferedRecord<>(
            Option.empty(), metadata, orderingValue);
        assert !emptyRecord.getRecordData().isPresent();
        
        System.out.println("All BufferedRecord tests passed!");
        
        // Test toString and equals
        System.out.println("Record toString: " + record.toString());
        BufferedRecord<String> equalRecord = new BufferedRecord<>(
            Option.of(testData), metadata, orderingValue);
        assert record.equals(equalRecord);
        assert record.hashCode() == equalRecord.hashCode();
        
        System.out.println("BufferedRecord functionality verified successfully!");
    }
}