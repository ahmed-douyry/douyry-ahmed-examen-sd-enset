package ma.enset.chatbotservice;
import jakarta.validation.Validation;
import ma.enset.chatbotservice.web.ChatController.ChatRequest;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
class ChatBotServiceApplicationTests {
    @Test void rejectsEmptyQuestions() {
        try (var factory=Validation.buildDefaultValidatorFactory()) {
            assertThat(factory.getValidator().validate(new ChatRequest(" "))).isNotEmpty();
            assertThat(factory.getValidator().validate(new ChatRequest("Liste les bénéficiaires"))).isEmpty();
        }
    }
}
