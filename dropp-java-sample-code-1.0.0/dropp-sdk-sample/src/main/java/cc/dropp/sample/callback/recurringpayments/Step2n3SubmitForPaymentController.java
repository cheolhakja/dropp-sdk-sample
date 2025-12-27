package cc.dropp.sample.callback.recurringpayments;

import cc.dropp.sample.SampleData;
import cc.dropp.sdk.client.Environment;
import cc.dropp.sdk.model.PaymentResponse;
import cc.dropp.sdk.model.RecurringPaymentP2P;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Slf4j
@Controller
public class Step2n3SubmitForPaymentController {
  private static final int SUCCESS_CODE = 0;

  private final RecurringPayments recurringPayments;

  public Step2n3SubmitForPaymentController(
      @Value("${dropp.environment}") Environment droppEnvironment, SampleData sampleData) {
    this.recurringPayments = new RecurringPayments(droppEnvironment, sampleData);
  }

  /** Match this mapping with url.recurring.payment in application.properties */
  @GetMapping("/sample/recurring/payment")
  public String submitForRecurringPayment(
      @RequestParam() String merchantId, @RequestParam() String productReference, Model model) {


    try {
      String token = getPreviouslySavedToken(merchantId, productReference);

      log.info("Recurring Payments Step 2");
      RecurringPaymentP2P p2p =
          recurringPayments.step2GetP2pForInvoice(merchantId, productReference);

      log.info("Recurring Payments Step 3");
      PaymentResponse paymentResponse = recurringPayments.step3SubmitP2pForPayment(p2p);
      log.info("{}", paymentResponse);

      model.addAttribute("status", getStatus(paymentResponse.getResponseCode()));
      model.addAttribute("statusCode", paymentResponse.getResponseCode());
      model.addAttribute("message", getMessage(paymentResponse));
      model.addAttribute("token", token);
    } catch (Exception e) {
      model.addAttribute("status", "Failed");
      model.addAttribute("message", e.getMessage());
    }

    return "response-info";
  }

  private String getPreviouslySavedToken(String merchantId, String productReference)
      throws IOException {
    String token = recurringPayments.getPreviouslySavedToken(merchantId, productReference);
    if (StringUtils.isBlank(token)) {
      throw new IllegalStateException(
          String.format(
              "Previously saved token for %s / %s not found.", merchantId, productReference));
    }
    return token;
  }

  private String getMessage(PaymentResponse paymentResponse) {
    if (paymentResponse.getResponseCode() == SUCCESS_CODE) {
      return "Payment Posted";
    }
    return paymentResponse.getErrors().toString();
  }

  private String getStatus(int responseCode) {
    return responseCode == SUCCESS_CODE ? "Success" : "Failed";
  }
}
