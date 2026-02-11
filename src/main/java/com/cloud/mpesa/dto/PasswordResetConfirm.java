package com.cloud.mpesa.dto;

/**
 * Password Reset Confirm DTO
 */
public class PasswordResetConfirm {
    private String resetCode;
    private String newPassword;

    public PasswordResetConfirm() {}

    public PasswordResetConfirm(String resetCode, String newPassword) {
        this.resetCode = resetCode;
        this.newPassword = newPassword;
    }

    public String getResetCode() {
        return resetCode;
    }

    public void setResetCode(String resetCode) {
        this.resetCode = resetCode;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }
}
