package in.phani.support.graph;

import in.phani.support.graph.ComplaintState;
import org.bsc.langgraph4j.checkpoint.PostgresSaver;
import org.bsc.langgraph4j.spring.ai.serializer.jackson.SpringAIJacksonStateSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CheckpointConfig {

    @Value("${spring.datasource.url}")
    private String jdbcUrl;

    @Value("${spring.datasource.username}")
    private String username;

    @Value("${spring.datasource.password}")
    private String password;

    @Bean
    public SpringAIJacksonStateSerializer<ComplaintState> stateSerializer() {
        return new SpringAIJacksonStateSerializer<>(ComplaintState::new);
    }

    @Bean
    public PostgresSaver postgresSaver(SpringAIJacksonStateSerializer<ComplaintState> stateSerializer) throws Exception {
        var withoutPrefix = jdbcUrl.replace("jdbc:postgresql://", "");
        var hostPort  = withoutPrefix.split("/")[0];
        var database  = withoutPrefix.split("/")[1];
        var host      = hostPort.split(":")[0];
        var port      = Integer.parseInt(hostPort.split(":")[1]);

        return PostgresSaver.builder()
                .host(host)
                .port(port)
                .database(database)
                .user(username)
                .password(password)
                .stateSerializer(stateSerializer)
                .createTables(true)
                .build();
    }
}