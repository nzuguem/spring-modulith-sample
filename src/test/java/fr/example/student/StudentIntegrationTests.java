package fr.example.student;

import fr.example.TestContainersConfiguration;
import fr.example.TestInfraConfiguration;
import fr.example.classroom.ClassroomServiceInterface;
import fr.example.classroom.internal.entity.Classroom;
import fr.example.core.configuration.db.MultiModuleFlywayMigrationStrategy;
import fr.example.establishment.EstablishmentServiceInterface;
import fr.example.establishment.internal.entity.Establishment;
import fr.example.establishment.spi.event.EstablishmentDeletedEvent;
import fr.example.student.internal.entity.Student;
import fr.example.student.internal.repository.StudentRepository;
import fr.example.student.spi.dto.StudentDTO;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.modulith.events.core.EventPublicationRepository;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.modulith.test.Scenario;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import tools.jackson.databind.json.JsonMapper;

import java.util.Collection;
import java.util.Date;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@ApplicationModuleTest(extraIncludes = "core", webEnvironment = RANDOM_PORT)
@Import({
        TestContainersConfiguration.class,
        MultiModuleFlywayMigrationStrategy.class,
        TestInfraConfiguration.class
})
class StudentIntegrationTests {

    @Autowired
    StudentRepository studentRepository;

    @Autowired
    MockMvcTester mockMvc;

    @Autowired
    JsonMapper jsonMapper;

    @Autowired
    EventPublicationRepository jpaEventPublicationRepository;

    @MockitoBean
    EstablishmentServiceInterface establishmentServiceInterface;

    @MockitoBean
    ClassroomServiceInterface classroomServiceInterface;

    @Test
    void should_create_student() {

        // Arrange
        var establishmentId = UUID.randomUUID();
        var classroomId = UUID.randomUUID();
        Mockito.when(this.establishmentServiceInterface.findEstablishmentById(establishmentId))
                .thenReturn(new Establishment());
        Mockito.when(this.classroomServiceInterface.findClassroomById(classroomId))
                .thenReturn(new Classroom());

        var studentDTO = StudentDTO.builder()
                .classroomId(classroomId)
                .establishmentId(establishmentId)
                .firstname("John")
                .lastname("Doe")
                .birthdate("2000-01-01")
                .build();

        // Act
        var result = this.mockMvc.post()
                .uri("/students")
                .contentType(APPLICATION_JSON_VALUE)
                .content(this.jsonMapper.writeValueAsString(studentDTO))
                .exchange();

        // Assert
        assertThat(result)
                .hasStatus(CREATED)
                .bodyJson()
                .convertTo(StudentDTO.class)
                .satisfies(s -> {
                    assertThat(s.id()).isNotNull();
                });
    }

    @Test
    void should_delete_student_when_establishment_deleted_published(Scenario scenario) {

        // Arrange
        var establishmentId = UUID.randomUUID();
        var classroomId = UUID.randomUUID();
        var student = new Student();
        student.setClassroomId(classroomId);
        student.setEstablishmentId(establishmentId);
        student.setFirstname("John");
        student.setLastname("Doe");
        student.setBirthdate(new Date());
        this.studentRepository.save(student);

        // Act & Assert
        scenario.publish(new EstablishmentDeletedEvent(establishmentId))
                .andWaitForStateChange(() -> this.studentRepository.findAllByEstablishmentId(establishmentId), Collection::isEmpty)
                .andVerify(result -> assertThat(result).isEmpty());
        await().until(() -> this.jpaEventPublicationRepository.findIncompletePublications().isEmpty());

    }
}
