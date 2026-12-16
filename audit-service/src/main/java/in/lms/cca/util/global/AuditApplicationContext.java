package in.lms.cca.util.global;

/**
 * The application (intent) a read request asks about. A renewal is audited under
 * the same username, so without it only the latest audit can be read.
 */
public final class AuditApplicationContext {

	private static final ThreadLocal<Long> INTENT_APP_ID = new ThreadLocal<>();

	private AuditApplicationContext() {
	}

	public static void setIntentAppId(Long intentAppId) {
		INTENT_APP_ID.set(intentAppId);
	}

	public static Long getIntentAppId() {
		return INTENT_APP_ID.get();
	}

	/** The id is stored as plain text or encrypted. */
	public static boolean matches(String storedIntentAppId) {
		Long wanted = INTENT_APP_ID.get();
		if (wanted == null || storedIntentAppId == null) {
			return false;
		}
		String decrypted = EncryptionUtil.decrypt(storedIntentAppId);
		return wanted.toString().equals((decrypted != null ? decrypted : storedIntentAppId).replace("\"", "").trim());
	}

	public static void clear() {
		INTENT_APP_ID.remove();
	}
}
