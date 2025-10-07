package com.project.lms.shared.validation;

import com.project.lms.modules.auth.api.dto.ChangePasswordRequest;
import com.project.lms.modules.auth.api.dto.UserRegistrationRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.lang.reflect.Method;

public class PasswordMatchValidator implements ConstraintValidator<PasswordMatch, Object> {

    @Override
    public boolean isValid(Object obj, ConstraintValidatorContext context) {
        if (obj == null) {
            return true;
        }

        String password = null;
        String confirmPassword = null;

        try {
            if (obj instanceof UserRegistrationRequest request) {
                password = request.getPassword();
                confirmPassword = request.getConfirmPassword();
            } else if (obj instanceof ChangePasswordRequest request) {
                password = request.getNewPassword();
                confirmPassword = request.getConfirmPassword();
            } else {
                // Use reflection for other classes
                Method passwordMethod = obj.getClass().getMethod("getPassword");
                Method confirmPasswordMethod = obj.getClass().getMethod("getConfirmPassword");
                password = (String) passwordMethod.invoke(obj);
                confirmPassword = (String) confirmPasswordMethod.invoke(obj);
            }
        } catch (Exception e) {
            return false;
        }

        if (password == null || confirmPassword == null) {
            return false;
        }

        boolean isValid = password.equals(confirmPassword);
        if (!isValid) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate("Passwords do not match")
                    .addPropertyNode("confirmPassword")
                    .addConstraintViolation();
        }
        return isValid;
    }
}

