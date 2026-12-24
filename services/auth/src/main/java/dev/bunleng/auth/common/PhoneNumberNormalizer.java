package dev.bunleng.auth.common;

import com.google.i18n.phonenumbers.NumberParseException;
import com.google.i18n.phonenumbers.PhoneNumberUtil;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class PhoneNumberNormalizer {

    private final PhoneNumberUtil util = PhoneNumberUtil.getInstance();

    public String normalize(String raw) {
        try {
            var number = util.parse(raw, "KH");
            if (!util.isValidNumber(number)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid phone number");
            }
            return util.format(number, PhoneNumberUtil.PhoneNumberFormat.E164);
        } catch (NumberParseException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid phone number");
        }
    }
}