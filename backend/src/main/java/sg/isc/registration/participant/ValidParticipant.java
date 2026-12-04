package sg.isc.registration.participant;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.time.LocalDate;
import java.time.Period;
import java.util.regex.Pattern;
import org.springframework.util.StringUtils;
import sg.isc.registration.participant.ParticipantDtos.ParticipantInput;

/** Residency-dependent rules for {@link ParticipantInput}; each violation is reported on the offending field. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ValidParticipant.Validator.class)
public @interface ValidParticipant {

    String message() default "Invalid participant particulars";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<ValidParticipant, ParticipantInput> {

        private static final Pattern PASSPORT = Pattern.compile("^[A-Za-z0-9]{5,20}$");
        private static final int MIN_AGE = 16;

        @Override
        public boolean isValid(ParticipantInput in, ConstraintValidatorContext ctx) {
            if (in == null) {
                return true;
            }
            ctx.disableDefaultConstraintViolation();
            boolean ok = true;
            if (in.dateOfBirth() != null && Period.between(in.dateOfBirth(), LocalDate.now()).getYears() < MIN_AGE) {
                ok = fail(ctx, "dateOfBirth", "Participant must be at least " + MIN_AGE + " years old");
            }
            if (in.residency() == Participant.Residency.LOCAL) {
                if (!SingaporeIdValidator.isValidNric(in.nric())) {
                    ok = fail(ctx, "nric", "Enter a valid NRIC (e.g. S1234567D)");
                }
                if (in.citizenship() == null) {
                    ok = fail(ctx, "citizenship", "Select Singapore Citizen or PR");
                }
            } else if (in.residency() == Participant.Residency.FOREIGNER) {
                if (in.passportNo() == null || !PASSPORT.matcher(in.passportNo().trim()).matches()) {
                    ok = fail(ctx, "passportNo", "Enter a valid passport number (5-20 letters/digits)");
                }
                if (!StringUtils.hasText(in.nationality())) {
                    ok = fail(ctx, "nationality", "Nationality is required");
                }
                if (in.passportExpiry() == null) {
                    ok = fail(ctx, "passportExpiry", "Passport expiry date is required");
                } else if (!in.passportExpiry().isAfter(LocalDate.now())) {
                    ok = fail(ctx, "passportExpiry", "Passport has expired");
                }
                if (StringUtils.hasText(in.fin()) && !SingaporeIdValidator.isValidFin(in.fin())) {
                    ok = fail(ctx, "fin", "Enter a valid FIN (e.g. F1234567N) or leave blank");
                }
            }
            return ok;
        }

        private static boolean fail(ConstraintValidatorContext ctx, String field, String message) {
            ctx.buildConstraintViolationWithTemplate(message).addPropertyNode(field).addConstraintViolation();
            return false;
        }
    }
}
