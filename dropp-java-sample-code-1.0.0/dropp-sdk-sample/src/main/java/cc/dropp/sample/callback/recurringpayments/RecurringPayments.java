package cc.dropp.sample.callback.recurringpayments;

import cc.dropp.sample.SampleData;
import cc.dropp.sdk.client.DroppClient;
import cc.dropp.sdk.client.DroppRecurringPaymentAuthorizationRequest;
import cc.dropp.sdk.client.DroppRecurringPaymentP2PRequest;
import cc.dropp.sdk.client.DroppRecurringPaymentProcessingRequest;
import cc.dropp.sdk.client.Environment;
import cc.dropp.sdk.exception.DroppClientException;
import cc.dropp.sdk.model.PaymentResponse;
import cc.dropp.sdk.model.PromiseToPayData;
import cc.dropp.sdk.model.RecurringPaymentAuthorizationRequest;
import cc.dropp.sdk.model.RecurringPaymentAuthorizationResponse;
import cc.dropp.sdk.model.RecurringPaymentData;
import cc.dropp.sdk.model.RecurringPaymentP2P;
import cc.dropp.sdk.utils.CommonUtils;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.ImmutablePair;

@Slf4j
public class RecurringPayments {

  private static final String DROPP_RPS_TOKEN_FILENAME = "dropp_rps_token.txt";
  private static final int SUCCESS_CODE = 0;

  private final ObjectMapper objectMapper;
  private final DroppClient droppClient;
  private final SampleData sampleData;

  public RecurringPayments(Environment droppEnvironment, SampleData sampleData) {
    this.objectMapper = CommonUtils.getObjectMapper();
    this.droppClient = DroppClient.instance(droppEnvironment);
    this.sampleData = sampleData;
    log.info("Using Dropp Environment: {}", droppEnvironment.name());
  }

  /**
   * Customer wallet or browser extension will callback your service with the customer signed
   * recurring payment authorization. Sign it as a merchant and submit to Dropp to record this
   * authorization.
   *
   * <p>Dropp will maintain this as a standing order that is valid until the expiration date or
   * until the customer cancels the recurring payment - whichever comes first.
   *
   * @param jsonRecurringPaymentAuthorization customer signed recurring payment authorization.
   * @return token string representing recorded recurring payment authorization and recurring
   *     payment details
   */
  ImmutablePair<String, RecurringPaymentData> step1SubmitAuthorization(
      String jsonRecurringPaymentAuthorization)
      throws DroppClientException, JsonProcessingException {

    if (StringUtils.isEmpty(jsonRecurringPaymentAuthorization)) {
      throw new IllegalStateException();
    }

    RecurringPaymentAuthorizationRequest data = getData(jsonRecurringPaymentAuthorization);
    assert data != null;

    RecurringPaymentData recurringPaymentData = data.getData();
    log.info("recurringPaymentData: {}", recurringPaymentData);

    // Recurring Payments Step 1. This is all that's needed.
    String merchantIdFromPayload =
        StringUtils.isEmpty(data.getData().getMerchantId())
            ? data.getData().getMerchantAccount()
            : data.getData().getMerchantId();

    RecurringPaymentAuthorizationResponse response =
        new DroppRecurringPaymentAuthorizationRequest(droppClient)
            .withRecurringPayment(data)
            .signByMerchant(sampleData.getPrivateKey(merchantIdFromPayload))
            .createToken();

    String token = response.getValue();

    // Save this token (in DB) for this customer,
    // for use later with every payment request
    // for this recurring payment.
    saveToken(merchantIdFromPayload, recurringPaymentData.getReference(), token);

    return ImmutablePair.of(token, recurringPaymentData);
  }

  /**
   * Based on existing, active authorization, a {@link PromiseToPayData} object
   * is created and signed by Dropp acting on behalf the customer.
   *
   * <p>You'd then sign and submit it for payment as a next step.
   *
   * @return {@link RecurringPaymentP2P}
   */
  RecurringPaymentP2P step2GetP2pForInvoice(String merchantId, String productReference)
      throws IOException, DroppClientException {
    // RPS Step 2
    return new DroppRecurringPaymentP2PRequest(droppClient)
        .withAmount(getInvoiceAmount())
        .withToken(getPreviouslySavedToken(merchantId, productReference))
        .withMerchantAccount(merchantId)
        .signByMerchant(sampleData.getPrivateKey(merchantId))
        .generateP2P();
  }

  /**
   * Once you have the P2P signed by Dropp (from Step 2), sign it as a merchant and submit for
   * payment.
   *
   * @param p2p {@link RecurringPaymentP2P} obtained from Step 2
   * @return Response of payment submission. {@link PaymentResponse#getResponseCode()} of zero
   *     indicates success.
   */
  PaymentResponse step3SubmitP2pForPayment(RecurringPaymentP2P p2p) throws DroppClientException {
    // RPS Step 3
    PaymentResponse paymentResponse =
        new DroppRecurringPaymentProcessingRequest(droppClient)
            .withP2p(p2p.getPaymentData())
            .signByMerchant(
                sampleData.getPrivateKey(
                    p2p.getPaymentData().invoiceData().getMerchantAccount().toString()))
            .submitPayment();

    if (paymentResponse.getResponseCode() == SUCCESS_CODE) {
      log.info("Payment Success");
    }
    return paymentResponse;
  }

  /**
   * A sample value is returned here, but typically you would get this from your data store or other
   * means.
   *
   * @return invoice amount to charge the customer for this installment recurring payment
   */
  private double getInvoiceAmount() {
    return 0.01;
  }

  /**
   * Parse the recurring payment authorization json into corresponding object
   *
   * @param json recurring payment authorization json
   * @return {@link RecurringPaymentAuthorizationRequest}
   */
  private RecurringPaymentAuthorizationRequest getData(String json) {
    if (StringUtils.isBlank(json)) {
      return null;
    }
    try {
      return objectMapper.readValue(json, RecurringPaymentAuthorizationRequest.class);
    } catch (JsonProcessingException e) {
      log.error("Error parsing p2p Json", e);
    }
    return null;
  }

  /**
   * Save this token (in DB) for this customer, for use later with every payment request for this
   * recurring payment.
   *
   * <p>In this sample implementation here, we just save it to a file.
   *
   * @param merchantId
   * @param productReference
   * @param token recurring payment authorization token to save for future use.
   * @return same token that is passed is also returned for convenience.
   */
  private String saveToken(String merchantId, String productReference, String token) {
    String content = String.format("%s\t%s\t%s%n", merchantId, productReference, token);
    try {
      Path path = Paths.get(DROPP_RPS_TOKEN_FILENAME);
      Files.write(
          path,
          content.getBytes(StandardCharsets.UTF_8),
          StandardOpenOption.CREATE,
          StandardOpenOption.APPEND);
      log.info("Token '{}' saved to file {}", content, path);
    } catch (IOException e) {
      log.error("Error persisting token", e);
    }
    return content;
  }

  /**
   * Get the token previously saved for this customer/service (from DB) and submit it along with
   * invoice amount to process the recurring payment.
   *
   * <p>In this sample implementation, we get the token from a file previously saved by {@link
   * #saveToken(String, String, String)}
   *
   * <p>Throws IllegalStateException if file is empty.
   *
   * @return previously saved token if available.
   * @throws IOException if error reading the file
   */
  String getPreviouslySavedToken(String merchantId, String productReference) throws IOException {
    List<String> lines;
    String errMsg = "Error reading previously saved token";
    lines = Files.readAllLines(Paths.get(DROPP_RPS_TOKEN_FILENAME));
    if (lines.isEmpty()) {
      throw new IllegalStateException(errMsg);
    }
    for (int i = lines.size()-1; i >= 0; i--) {
      String line = lines.get(i);
      String[] attributes = line.split("\t");
      if (attributes[0].equalsIgnoreCase(merchantId)
          && attributes[1].equalsIgnoreCase(productReference)) {
        return attributes[2];
      }
    }
    throw new IllegalStateException(
        String.format("No token found for %s / %s", merchantId, productReference));
  }
}
