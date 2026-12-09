package sg.isc.registration.certificate;

/** A rendered e-certificate, ready to download or attach. */
public record CertificatePdf(String fileName, byte[] content) {}
