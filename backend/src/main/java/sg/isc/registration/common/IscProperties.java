package sg.isc.registration.common;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "isc")
public record IscProperties(Admin admin, Mail mail, Centre centre) {

    public record Admin(String username, String password, String displayName) {}

    public record Mail(String from, String fromName) {}

    public record Centre(String name, String address, String counterHours, String counterPhone, String counterEmail) {}
}
