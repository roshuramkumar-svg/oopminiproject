package com.lumen.auth;

import com.lumen.dao.AccountDao;
import com.lumen.exception.ValidationException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Arrays;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

public final class AuthService {
    public record Login(Account account, String token, long expiresAt) {}

    private static final long SESSION_LIFETIME_MILLIS = 30L * 24 * 60 * 60 * 1000;
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String DUMMY_HASH = new PasswordHasher().hash("not-a-real-password".toCharArray());

    private final AccountDao accounts;
    private final PasswordHasher passwords;
    private final EmailSender emailSender;

    public AuthService(AccountDao accounts) {
        this(accounts, new PasswordHasher(), new SmtpEmailSender());
    }

    public AuthService(AccountDao accounts, EmailSender emailSender) {
        this(accounts, new PasswordHasher(), emailSender);
    }

    AuthService(AccountDao accounts, PasswordHasher passwords) {
        this(accounts, passwords, new SmtpEmailSender());
    }

    AuthService(AccountDao accounts, PasswordHasher passwords, EmailSender emailSender) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.emailSender = emailSender;
    }

    public Login register(String emailInput, String displayNameInput, char[] password) throws ValidationException {
        try {
            String email = normalizeEmail(emailInput);
            String displayName = displayNameInput == null ? "" : displayNameInput.trim();
            validateEmail(email);
            if (displayName.isBlank() || displayName.length() > 80) {
                throw new ValidationException("Enter a name between 1 and 80 characters.");
            }
            validatePassword(password);
            String token = newToken();
            long expiresAt = System.currentTimeMillis() + SESSION_LIFETIME_MILLIS;
            Account account = accounts.register(email, displayName, passwords.hash(password),
                    hashToken(token), expiresAt);
            return new Login(account, token, expiresAt);
        } catch (IllegalArgumentException e) {
            throw new ValidationException(e.getMessage());
        } finally {
            if (password != null) Arrays.fill(password, '\0');
        }
    }

    public Login login(String emailInput, char[] password) throws ValidationException {
        try {
            String email = normalizeEmail(emailInput);
            validateEmail(email);
            if (password == null || password.length == 0) throw new ValidationException("Enter your password.");
            Optional<AccountDao.Credentials> match = accounts.findCredentials(email);
            String storedHash = match.map(AccountDao.Credentials::passwordHash).orElse(DUMMY_HASH);
            boolean valid = passwords.verify(password, storedHash);
            if (match.isEmpty() || !valid) throw new ValidationException("Email or password is incorrect.");
            String token = newToken();
            long expiresAt = System.currentTimeMillis() + SESSION_LIFETIME_MILLIS;
            accounts.removeExpiredSessions(System.currentTimeMillis());
            accounts.createSession(match.get().account().id(), hashToken(token), expiresAt);
            return new Login(match.get().account(), token, expiresAt);
        } finally {
            if (password != null) Arrays.fill(password, '\0');
        }
    }

    public Optional<Account> authenticate(String token) {
        if (token == null || token.length() < 32 || token.length() > 128) return Optional.empty();
        return accounts.findSessionAccount(hashToken(token), System.currentTimeMillis());
    }

    public void logout(String token) {
        if (token != null && token.length() >= 32 && token.length() <= 128) {
            accounts.deleteSession(hashToken(token));
        }
    }

    public void requestPasswordReset(String emailInput) {
        if (!emailSender.isConfigured()) {
            throw new EmailDeliveryException("Password recovery email is not configured. Set the LUMEN_SMTP_* environment variables and restart Lumen.");
        }
        String email = normalizeEmail(emailInput);
        if (email.length() > 254 || !EMAIL.matcher(email).matches()) return;
        Optional<AccountDao.Credentials> match = accounts.findCredentials(email);
        if (match.isEmpty()) {
            passwords.verify("000000".toCharArray(), DUMMY_HASH);
            return;
        }

        long now = System.currentTimeMillis();
        String code = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
        String codeHash = passwords.hash(code.toCharArray());
        String accountId = match.get().account().id();
        boolean issued = accounts.issuePasswordResetCode(accountId, codeHash,
                now, now + Duration.ofMinutes(15).toMillis());
        if (!issued) return;
        try {
            emailSender.send(email, "Your Lumen password reset code",
                    "Your Lumen verification code is " + code + ".\n\n"
                            + "It expires in 15 minutes and can only be used once. "
                            + "If you did not request this, you can ignore this email.");
        } catch (EmailDeliveryException e) {
            accounts.deletePasswordResetCode(accountId, codeHash);
            throw e;
        }
    }

    public void resetPassword(String emailInput, String codeInput, char[] newPassword)
            throws ValidationException {
        try {
            String email = normalizeEmail(emailInput);
            validateEmail(email);
            validatePassword(newPassword);
            String code = codeInput == null ? "" : codeInput.trim();
            if (!code.matches("[0-9]{6}")) {
                throw new ValidationException("Enter the six-digit verification code.");
            }

            Optional<AccountDao.Credentials> match = accounts.findCredentials(email);
            if (match.isEmpty()) throw invalidResetCode();
            String accountId = match.get().account().id();
            long now = System.currentTimeMillis();
            Optional<AccountDao.ResetChallenge> challenge = accounts.findPasswordResetCode(accountId);
            if (challenge.isEmpty() || challenge.get().expiresAt() <= now || challenge.get().attempts() >= 5) {
                throw invalidResetCode();
            }
            AccountDao.ResetChallenge current = challenge.get();
            if (!passwords.verify(code.toCharArray(), current.codeHash())) {
                accounts.incrementResetAttempts(accountId, current.codeHash(), now);
                throw invalidResetCode();
            }
            if (!accounts.completePasswordReset(accountId, current.codeHash(),
                    passwords.hash(newPassword), now)) {
                throw invalidResetCode();
            }
        } finally {
            if (newPassword != null) Arrays.fill(newPassword, '\0');
        }
    }

    private static ValidationException invalidResetCode() {
        return new ValidationException("That code is invalid or expired. Request a new code and try again.");
    }

    private static void validateEmail(String email) throws ValidationException {
        if (email.length() > 254 || !EMAIL.matcher(email).matches()) {
            throw new ValidationException("Enter a valid email address.");
        }
    }

    private static void validatePassword(char[] password) throws ValidationException {
        if (password == null || password.length < 10 || password.length > 128) {
            throw new ValidationException("Use a password between 10 and 128 characters.");
        }
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private static String newToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hashToken(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(digest);
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException("Session hashing is unavailable", e);
        }
    }
}
