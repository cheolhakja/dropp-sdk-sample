package cc.dropp.sample;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.PostConstruct;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class SampleData {

  private static final String SEPARATOR = ",";
  private final List<Map<String, String>> data = new ArrayList<>();

  @Value("${url.single.payment}")
  private String urlSinglePayment;

  @Value("${url.recurring.authorization}")
  private String urlRecurringAuthorization;

  @Value("${url.recurring.payment}")
  private String urlRecurringPayment;

  @Value("${url.recurring.all}")
  private String urlRecurringAll;
  
  @Value("${sample.data.filename:merchant-sample-data.txt}")
  private String sampleDataFilename;

  @PostConstruct
  void loadData() throws IOException {
    Path filePath = Paths.get(sampleDataFilename);
    log.info("Reading sample data from '{}'", filePath.toAbsolutePath());

    List<String> lines = Files.readAllLines(filePath);
    if (lines.isEmpty()) {
      throw new IllegalStateException("No data found");
    }

    this.data.clear();
    String[] header = lines.get(0).split(SEPARATOR);
    log.info("Header length: {}", header.length);

    // skip header line and start from 1st data line
    for (int ln = 1; ln < lines.size(); ln++) {
      String[] values = lines.get(ln).split(SEPARATOR);
      log.info("{}. Values length: {}", ln, values.length);
      if (header.length != values.length) {
        throw new IllegalStateException("Header and Data columns doesn't match.");
      }
      Map<String, String> dataRow = new HashMap<>();
      for (int column = 0; column < values.length; column++) {
        dataRow.put(header[column].trim(), values[column].trim());
      }
      if ("recurring".equalsIgnoreCase(dataRow.get("payment_type"))) {
        dataRow.put("callback_url", urlRecurringAll);
        dataRow.put("auth_callback_url", urlRecurringAuthorization);
        dataRow.put("payment_url", urlRecurringPayment);
      } else if ("single".equalsIgnoreCase(dataRow.get("payment_type"))) {
        dataRow.put("callback_url", urlSinglePayment);
      }
      this.data.add(dataRow);
    }

    log.info("Sample Data loaded: {}", this.data.size());
  }

  public List<Map<String, String>> getData() {
    return Collections.unmodifiableList(data);
  }

  public String getPrivateKey(@NonNull String merchantId) {
    return data.stream()
        .filter(m -> merchantId.equalsIgnoreCase(m.get("merchant_id")))
        .map(m -> m.get("private_key"))
        .findAny()
        .orElseThrow(() -> new IllegalArgumentException("Unknown merchant " + merchantId));
  }
}
