package cc.dropp.sample.callback;

import cc.dropp.sample.SampleData;
import cc.dropp.sdk.client.DroppClient;
import cc.dropp.sdk.client.DroppPaymentRequest;
import cc.dropp.sdk.client.Environment;
import cc.dropp.sdk.exception.DroppClientException;
import cc.dropp.sdk.model.InvoiceData;
import cc.dropp.sdk.model.PaymentResponse;
import cc.dropp.sdk.model.PromiseToPayData;
import cc.dropp.sdk.utils.CommonUtils;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Slf4j
@Controller
public class CallbackController {

  private static final int SUCCESS_CODE = 0;

  private final ObjectMapper objectMapper;
  private final SampleData sampleData;

  @Value("${dropp.environment}")
  private Environment droppEnvironment;

  public CallbackController(SampleData sampleData) {
    this.objectMapper = CommonUtils.getObjectMapper();
    this.sampleData = sampleData;
  }

  /** Match this mapping with url.single.payment in application.properties */
  @GetMapping("/sample/callback")
  public String callbackFromWallet(@RequestParam String p2p, Model model) {

    // P2P Object from JSON
    // Use the PromiseToPayData object to
    // validate invoice data and any other relevant details.
    PromiseToPayData p2pData = getP2PData(p2p);

    try {

      // Perform any necessary validation.
      // Simple, sample validation included below.
      // Add more validations as needed for your case.
      validate(p2pData);

      // Create Dropp Payment Request, Sign and Submit for payment.
      PaymentResponse response = signAndSubmit(p2pData);

      model.addAttribute("status", getStatus(response.getResponseCode()));
      model.addAttribute("statusCode", response.getResponseCode());
      model.addAttribute("message", getMessage(response));

    } catch (Exception e) {
      model.addAttribute("status", "Failed");
      model.addAttribute("message", e.getMessage());
    }

    return "response-info";
  }

  /**
   * Take customer signed invoice data, sign it by merchant and submit to process for payment.
   *
   * @param p2pData PromiseToPay data containing invoice data signed by the customer, typically
   *     received from customer wallet/extension.
   * @return response from Dropp server indicating status of the payment.
   * @see PaymentResponse
   */
  private PaymentResponse signAndSubmit(PromiseToPayData p2pData) throws DroppClientException {
    // #1. Create Dropp Payment Request, Sign.
    DroppPaymentRequest paymentRequest =
        DroppPaymentRequest.newDroppPaymentRequest(DroppClient.instance(droppEnvironment))
            .withP2p(p2pData)
            .signByMerchant(
                sampleData.getPrivateKey(p2pData.invoiceData().getMerchantAccount().toString()));

    log.info("The P2P (Merchant Signed):: " + paymentRequest.getP2p());

    // #2. Submit for payment
    PaymentResponse response = paymentRequest.submitPayment();

    log.info("The Payment Response is :: " + response);

    return response;
  }

  private void validateTimestamp(Instant timestamp) {
    if (timestamp == null) throw new IllegalArgumentException("Empty timestamp");
    // Choose a duration that's suitable for your case.
    // Dropp service might have its own check. 
    // As a general rule of thumb, pick 180 seconds or less.
    long allowedDurationInSeconds = 180;
    if (Instant.now().isAfter(timestamp.plusSeconds(allowedDurationInSeconds))) {
      throw new IllegalStateException("Transaction Expired");
    }
  }

  private void validate(PromiseToPayData p2pData) {
    if (p2pData == null) throw new IllegalStateException("Empty P2P");
    log.info("p2pData: {}", p2pData);
    validateTimestamp(p2pData.getTimeStamp());
    validateInvoice(p2pData.invoiceData());
  }

  private void validateInvoice(InvoiceData invoiceData) {
    if (invoiceData == null) throw new IllegalStateException("Empty Invoice");
    validateProductDetails(invoiceData);
  }

  /**
   * You'd crosscheck the invoice data received with the listing from your catalog.
   *
   * <p>This is noop implementation. Something like the below:
   *
   * <pre>
   * Product product = getProductFromCatalog(invoiceData.getReference());
   * if (product.reference.equalsIgnoreCase(invoiceData.getReference())
   *     && product.amount == invoiceData.getAmount()
   *     && product.currency.name().equals(invoiceData.getCurrency())
   *     && product.details.equalsIgnoreCase(invoiceData.getDetails())
   *     && merchantId.equals(invoiceData.getMerchantAccount().toString())) {
   *   return;
   * }
   * throw new IllegalStateException("Invalid Invoice Data");
   * </pre>
   *
   * @param invoiceData to validate against catalog listing
   */
  private void validateProductDetails(@SuppressWarnings("unused") InvoiceData invoiceData) {
    // Sample shown in the doc
    // This is noop implementation.
  }

  private PromiseToPayData getP2PData(String p2pJson) {
    if (StringUtils.isBlank(p2pJson)) {
      return null;
    }
    try {
      return objectMapper.readValue(p2pJson, PromiseToPayData.class);
    } catch (JsonProcessingException e) {
      log.error("Error parsing p2p Json", e);
    }
    return null;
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
