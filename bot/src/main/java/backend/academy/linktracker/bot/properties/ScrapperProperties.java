package backend.academy.linktracker.bot.properties;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.validator.constraints.URL;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app.scrapper")
@Validated
@Getter
@Setter
@EqualsAndHashCode
@NoArgsConstructor
public class ScrapperProperties {

    @NotEmpty
    @URL
    private String url;

    @NotNull
    private ClientType apiType = ClientType.HTTP;

    @NotNull
    private ClientType clientType = ClientType.HTTP;
    
    private int timeoutMs = 5000;

    public enum ClientType {
        HTTP,
        GRPC,
        KAFKA
    }
}
