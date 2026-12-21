package com.aurenor.payments.domain.identifiers;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IdentifierValidationTest {

    @ParameterizedTest
    @ValueSource(strings = {"152073419", "159300266", "164488128", "177022597"})
    void acceptsRoutingNumbersWithValidCheckDigit(String routing) {
        assertTrue(AbaRoutingNumber.isValid(routing));
    }

    @ParameterizedTest
    @ValueSource(strings = {"152073418", "15207341", "1520734190", "15207341A", "000000000", ""})
    void rejectsMalformedRoutingNumbers(String routing) {
        assertFalse(AbaRoutingNumber.isValid(routing));
    }

    @Test
    void rejectsNullRoutingNumber() {
        assertFalse(AbaRoutingNumber.isValid(null));
    }

    @Test
    void computesCheckDigit() {
        assertEquals(9, AbaRoutingNumber.checkDigit("15207341"));
        assertThrows(IllegalArgumentException.class, () -> AbaRoutingNumber.checkDigit("1520734"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"DE89370400440532013000", "GB82WEST12345698765432", "GB82 WEST 1234 5698 7654 32"})
    void acceptsValidIbans(String iban) {
        assertTrue(Iban.isValid(iban));
    }

    @ParameterizedTest
    @ValueSource(strings = {"DE89370400440532013001", "GB82WEST1234569876543", "1289370400440532013000", "DE8937"})
    void rejectsInvalidIbans(String iban) {
        assertFalse(Iban.isValid(iban));
    }

    @Test
    void extractsIbanCountry() {
        assertEquals("DE", Iban.countryCode("de89 3704 0044 0532 0130 00"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"AURNUS30", "AURNUS30XXX", "EXMPDEF0XXX"})
    void acceptsValidBics(String bic) {
        assertTrue(Bic.isValid(bic));
    }

    @ParameterizedTest
    @ValueSource(strings = {"AURNUS3", "aurnus30", "AURN1S30", "AURNUS30XX"})
    void rejectsInvalidBics(String bic) {
        assertFalse(Bic.isValid(bic));
    }

    @Test
    void recognisesTestBic() {
        assertTrue(Bic.isTestBic("AURNUS30XXX"));
        assertFalse(Bic.isTestBic("ABCDUS33XXX"));
    }
}
