package cc.dropp.sample.callback.recurringpayments;

import cc.dropp.sample.SampleData;
import cc.dropp.sdk.client.Environment;
import cc.dropp.sdk.exception.DroppClientException;
import cc.dropp.sdk.model.PaymentResponse;
import cc.dropp.sdk.model.RecurringPaymentData;
import cc.dropp.sdk.model.RecurringPaymentP2P;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Slf4j
@Controller
public class AllStepsController {

  private static final int SUCCESS_CODE = 0;
  private final RecurringPayments recurringPayments;

  public AllStepsController(
      @Value("${dropp.environment}") Environment droppEnvironment, SampleData sampleData) {
    this.recurringPayments = new RecurringPayments(droppEnvironment, sampleData);
  }

  /** Match this mapping with url.recurring.all in application.properties */
  @GetMapping("/sample/recurring/callback")
  public String recurringPaymentCallback(
      @RequestParam("RecurringData") String recurringData, Model model) {

    log.info("Callback Param received: {}", recurringData);

    try {
      // Recurring Payments Step 1
      log.info("Recurring Payments Step 1");
      ImmutablePair<String, RecurringPaymentData> step1Result =
          recurringPayments.step1SubmitAuthorization(recurringData);
      log.info("step1Result: {}", step1Result);

      // Recurring Payments Step 2
      log.info("Recurring Payments Step 2");
      String merchantAccount = step1Result.right.getMerchantAccount();
      String productReference = step1Result.right.getReference();
      RecurringPaymentP2P p2p =
          recurringPayments.step2GetP2pForInvoice(merchantAccount, productReference);
      log.info("p2p: {}", p2p);

      // Recurring Payments Step 3
      log.info("Recurring Payments Step 3");
      PaymentResponse paymentResponse = recurringPayments.step3SubmitP2pForPayment(p2p);
      log.info("paymentResponse: {}", paymentResponse);

      model.addAttribute("status", getStatus(paymentResponse.getResponseCode()));
      model.addAttribute("statusCode", paymentResponse.getResponseCode());
      model.addAttribute("message", getMessage(paymentResponse));
      model.addAttribute("data", step1Result.right);
      model.addAttribute("token", step1Result.left);

    } catch (DroppClientException | IOException e) {
      model.addAttribute("status", "Failed");
      model.addAttribute("message", e.getMessage());
    }

    return "response-info";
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
