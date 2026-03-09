package fr.example.classroom;

import fr.example.TestContainersConfiguration;
import fr.example.TestInfraConfiguration;
import fr.example.classroom.internal.entity.Classroom;
import fr.example.classroom.internal.repository.ClassroomRepository;
import fr.example.classroom.spi.dto.ClassroomDTO;
import fr.example.core.configuration.db.MultiModuleFlywayMigrationStrategy;
import fr.example.establishment.EstablishmentServiceInterface;
import fr.example.establishment.internal.entity.Establishment;
import fr.example.establishment.spi.dto.EstablishmentDTO;
import fr.example.establishment.spi.event.EstablishmentDeletedEvent;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.modulith.events.core.EventPublicationRepository;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.modulith.test.Scenario;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.Collection;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static org.springframework.http.HttpStatus.*;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@ApplicationModuleTest(extraIncludes = "core", webEnvironment = RANDOM_PORT)
@Import({
        TestContainersConfiguration.class,
        MultiModuleFlywayMigrationStrategy.class,
        TestInfraConfiguration.class
})
class ClassroomIntegrationTests {

    @Autowired
    MockMvcTester mockMvc;

    @Autowired
    JsonMapper jsonMapper;

    @Autowired
    ClassroomRepository classroomRepository;

    @Autowired
    EventPublicationRepository jpaEventPublicationRepository;

    @MockitoBean
    EstablishmentServiceInterface establishmentServiceInterface;

    @Test
    void should_create_classroom() {

        // Arrange
        var establishmentId = UUID.randomUUID();
        Mockito.when(this.establishmentServiceInterface.findEstablishmentById(establishmentId))
                .thenReturn(new Establishment());
        Mockito.when(this.establishmentServiceInterface.getMaxNumberOfClassroomByEstablishmentId(establishmentId))
                .thenReturn(1);

        var classroomDTO = ClassroomDTO.builder()
                .name("Classe X")
                .establishmentId(establishmentId)
                .level("6ème")
                .maxStudentsCapacity(35)
                .build();

        // Act
        var result = this.mockMvc.post()
                .uri("/classrooms")
                .contentType(APPLICATION_JSON_VALUE)
                .content(jsonMapper.writeValueAsString(classroomDTO))
                .exchange();

        // Assert
        assertThat(result)
                .hasStatus(CREATED)
                .bodyJson()
                .convertTo(ClassroomDTO.class)
                .satisfies(c -> {
                    assertThat(c.id()).isNotNull();
                });
    }

    @Test
    void should_delete_classroom_when_establishment_deleted_published(Scenario scenario) {

        // Arrange
        var establishmentId = UUID.randomUUID();
        var classroom = new Classroom();
        classroom.setName("Classe X");
        classroom.setLevel("6ème");
        classroom.setMaxStudentsCapacity(35);
        classroom.setEstablishmentId(establishmentId);
        this.classroomRepository.save(classroom);

        // Act & Assert
        scenario.publish(new EstablishmentDeletedEvent(establishmentId))
                .andWaitForStateChange(() -> this.classroomRepository.findByEstablishmentId(establishmentId), Collection::isEmpty)
                .andVerify(result -> assertThat(result).isEmpty());
        await().until(() -> this.jpaEventPublicationRepository.findIncompletePublications().isEmpty());

    }
}
