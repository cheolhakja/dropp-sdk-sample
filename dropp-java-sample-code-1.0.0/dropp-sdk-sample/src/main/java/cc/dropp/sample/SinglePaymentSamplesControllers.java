package cc.dropp.sample;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SinglePaymentSamplesControllers {

  private final List<Map<String, String>> sampleData;

  public SinglePaymentSamplesControllers(SampleData sampleData) {
    this.sampleData =
        sampleData.getData().stream()
            .filter(m -> "single".equalsIgnoreCase(m.get("payment_type")))
            .collect(Collectors.toList());
  }

  @GetMapping("/single")
  public String getSinglesPage(Model model) {
    model.addAttribute("sampleData", sampleData);
    return "single-samples";
  }
}
