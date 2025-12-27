package cc.dropp.sample.callback.recurringpayments;

import cc.dropp.sample.SampleData;
import cc.dropp.sdk.client.Environment;
import cc.dropp.sdk.exception.DroppClientException;
import cc.dropp.sdk.model.RecurringPaymentData;
import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Slf4j
@Controller
public class Step1RecurringAuthorizationController {

  private final RecurringPayments recurringPayments;

  public Step1RecurringAuthorizationController(
      @Value("${dropp.environment}") Environment droppEnvironment, SampleData sampleData) {
    this.recurringPayments = new RecurringPayments(droppEnvironment, sampleData);
  }

  /** Match this mapping with url.recurring.authorization in application.properties */
  @GetMapping("/sample/recurring/auth")
  public String recurringAuthorization(
      @RequestParam("RecurringData") String recurringData, Model model) {

    // RPS Step 1
    log.info("Recurring Payments Step 1");
    try {
      ImmutablePair<String, RecurringPaymentData> result =
          recurringPayments.step1SubmitAuthorization(recurringData);
      log.info("result: {}", result);

      String token = result.left;
      model.addAttribute("token", token);
      model.addAttribute("data", result.right);

      model.addAttribute("status", StringUtils.isBlank(token) ? "Failed" : "Success");

    } catch (DroppClientException | JsonProcessingException e) {
      model.addAttribute("status", "Failed");
      model.addAttribute("message", e.getMessage());
    }

    return "response-info";
  }
}
