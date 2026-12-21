package com.aurenor.payments.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

/** Externalised payments configuration, bound from {@code aurenor.payments.*}. */
@ConfigurationProperties(prefix = "aurenor.payments")
public class PaymentsProperties {

    private String bankName = "Aurenor Bank, N.A.";
    private String bankBic = "AURNUS30XXX";
    private String bankRoutingNumber = "152073419";
    private BigDecimal wireThreshold = new BigDecimal("250000.00");
    private BigDecimal sameDayAchLimit = new BigDecimal("1000000.00");
    private String sameDayAchCutoff = "16:15";
    private String fedwireCutoff = "17:30";
    private String operatingZone = "America/New_York";
    private BigDecimal maxSingleAmount = new BigDecimal("50000000.00");
    private String achOperatorRouting = "150000015";
    private String achOperatorName = "SYNTHETIC ACH OPERATOR";
    private String screeningMode = "local";
    private String screeningServiceUrl = "http://localhost:8091";

    public String getBankName() { return bankName; }
    public void setBankName(String bankName) { this.bankName = bankName; }
    public String getBankBic() { return bankBic; }
    public void setBankBic(String bankBic) { this.bankBic = bankBic; }
    public String getBankRoutingNumber() { return bankRoutingNumber; }
    public void setBankRoutingNumber(String bankRoutingNumber) { this.bankRoutingNumber = bankRoutingNumber; }
    public BigDecimal getWireThreshold() { return wireThreshold; }
    public void setWireThreshold(BigDecimal wireThreshold) { this.wireThreshold = wireThreshold; }
    public BigDecimal getSameDayAchLimit() { return sameDayAchLimit; }
    public void setSameDayAchLimit(BigDecimal sameDayAchLimit) { this.sameDayAchLimit = sameDayAchLimit; }
    public String getSameDayAchCutoff() { return sameDayAchCutoff; }
    public void setSameDayAchCutoff(String sameDayAchCutoff) { this.sameDayAchCutoff = sameDayAchCutoff; }
    public String getFedwireCutoff() { return fedwireCutoff; }
    public void setFedwireCutoff(String fedwireCutoff) { this.fedwireCutoff = fedwireCutoff; }
    public String getOperatingZone() { return operatingZone; }
    public void setOperatingZone(String operatingZone) { this.operatingZone = operatingZone; }
    public BigDecimal getMaxSingleAmount() { return maxSingleAmount; }
    public void setMaxSingleAmount(BigDecimal maxSingleAmount) { this.maxSingleAmount = maxSingleAmount; }
    public String getAchOperatorRouting() { return achOperatorRouting; }
    public void setAchOperatorRouting(String achOperatorRouting) { this.achOperatorRouting = achOperatorRouting; }
    public String getAchOperatorName() { return achOperatorName; }
    public void setAchOperatorName(String achOperatorName) { this.achOperatorName = achOperatorName; }
    public String getScreeningMode() { return screeningMode; }
    public void setScreeningMode(String screeningMode) { this.screeningMode = screeningMode; }
    public String getScreeningServiceUrl() { return screeningServiceUrl; }
    public void setScreeningServiceUrl(String screeningServiceUrl) { this.screeningServiceUrl = screeningServiceUrl; }
}
