package fr.example.establishment;

import fr.example.TestContainersConfiguration;
import fr.example.TestInfraConfiguration;
import fr.example.core.configuration.db.MultiModuleFlywayMigrationStrategy;
import fr.example.establishment.internal.entity.Establishment;
import fr.example.establishment.internal.repository.EstablishmentRepository;
import fr.example.establishment.spi.dto.EstablishmentDTO;
import fr.example.establishment.spi.event.EstablishmentDeletedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.modulith.test.AssertablePublishedEvents;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@ApplicationModuleTest(extraIncludes = "core", webEnvironment = RANDOM_PORT)
@Import({
        TestContainersConfiguration.class,
        MultiModuleFlywayMigrationStrategy.class,
        TestInfraConfiguration.class
})
class EstablishmentIntegrationTests {

    @Autowired
    MockMvcTester mockMvc;

    @Autowired
    JsonMapper jsonMapper;

    @Autowired
    EstablishmentRepository establishmentRepository;

    @Test
    void should_create_establishment() {

        // Arrange
        var establishmentDTO = EstablishmentDTO.builder()
                .name("College X")
                .nbMaxClassroom(35)
                .build();

        // Act
        var result = this.mockMvc.post()
                .uri("/establishments")
                .contentType(APPLICATION_JSON_VALUE)
                .content(jsonMapper.writeValueAsString(establishmentDTO))
                .exchange();

        // Assert
        assertThat(result)
                .hasStatus(CREATED)
                .bodyJson()
                .convertTo(EstablishmentDTO.class)
                .satisfies(e -> {
                    assertThat(e.id()).isNotNull();
                });
    }

    @Test
    void should_delete_establishment_and_publish(AssertablePublishedEvents publishedEvents) {
        // Arrange
        var establishment = new Establishment();
        establishment.setName("College Y");
        establishment.setNbMaxClassroom(100);
        var establishmentSaved = this.establishmentRepository.save(establishment);

        // Act
        var result = this.mockMvc.delete()
                .uri("/establishments/{establishmentId}", establishmentSaved.getId())
                .exchange();

        // Assert
        assertThat(result)
                .hasStatus2xxSuccessful();
        assertThat(publishedEvents)
                .contains(EstablishmentDeletedEvent.class)
                .matching(EstablishmentDeletedEvent::establishmentId, establishmentSaved.getId());
    }
}
