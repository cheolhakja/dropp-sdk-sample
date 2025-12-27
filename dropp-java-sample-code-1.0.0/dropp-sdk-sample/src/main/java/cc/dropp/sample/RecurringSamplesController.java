package cc.dropp.sample;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class RecurringSamplesController {

  private final List<Map<String, String>> sampleData;

  public RecurringSamplesController(SampleData sampleData) {
    this.sampleData =
        sampleData.getData().stream()
            .filter(m -> "recurring".equalsIgnoreCase(m.get("payment_type")))
            .collect(Collectors.toList());
  }

  @GetMapping("/recurring")
  public String getRecurringPage(Model model) {
    model.addAttribute("sampleData", sampleData);
    return "recurring-samples";
  }
}
