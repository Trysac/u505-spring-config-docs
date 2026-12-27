package io.github.trysac.spring_config_docs;

/** Raised when the metadata file cannot be read or has an unexpected shape. */
public final class MetadataException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  /** Stable machine-readable error code. */
  public static final String CODE = "METADATA_INVALID";

  /**
   * Creates the exception.
   *
   * @param message the message, starting with {@code cannot read metadata: }
   */
  public MetadataException(String message) {
    super(message);
  }

  /**
   * Creates the exception with a cause.
   *
   * @param message the message, starting with {@code cannot read metadata: }
   * @param cause the underlying cause
   */
  public MetadataException(String message, Throwable cause) {
    super(message, cause);
  }

  /**
   * Returns the stable machine-readable error code.
   *
   * @return the code, always {@link #CODE}
   */
  public String code() {
    return CODE;
  }
}
