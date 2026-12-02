package com.example.application;

import com.example.application.data.ClassEntity;
import com.example.application.data.Reservation;
import com.example.application.data.ReservationStatus;
import com.example.application.data.User;
import com.example.application.service.ClassService;
import com.example.application.service.ReservationService;
import com.example.application.service.UserManagementService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Route(value = "classes", layout = MainLayout.class)
@PageTitle("Clases")
@PermitAll
public class ClassesView extends VerticalLayout {

    private final ClassService classService;
    private final ReservationService reservationService;
    private final UserManagementService userService;
    private final Grid<ClassEntity> grid;

    @Autowired
    public ClassesView(ClassService classService, ReservationService reservationService, UserManagementService userService) {
        this.classService = classService;
        this.reservationService = reservationService;
        this.userService = userService;
        this.grid = new Grid<>(ClassEntity.class);

        List<ClassEntity> classes = classService.findAllClasses();
        grid.setItems(classes);

        // Definir los nombres de las columnas en español
        grid.setColumns("name", "description", "instructor.name");
        grid.getColumnByKey("name").setHeader("Nombre");
        grid.getColumnByKey("description").setHeader("Descripción");
        grid.getColumnByKey("instructor.name").setHeader("Instructor");

        // Añadir columna personalizada para el horario
        grid.addColumn(classEntity -> formatDateTime(classEntity.getSchedule()))
                .setHeader("Horario");

        // Añadir columna personalizada para la capacidad
        grid.addColumn(c -> reservationService.plazasOcupadas(c) + "/" + c.getCapacity())
        .setHeader("Capacidad");

        // Añadir botón de reserva
        grid.addComponentColumn(this::createReserveButton).setHeader("Reservar");

        add(grid);
        setSizeFull();
    }

    private Button createReserveButton(ClassEntity classEntity) {
        Button reserveButton = new Button("Reservar");
        reserveButton.addClickListener(e -> reserveClass(classEntity));
        return reserveButton;
    }

    @Transactional
    private void reserveClass(ClassEntity classEntity) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userService.loadUserByUsername(username);
        try {
            reservationService.solicitar(user, classEntity.getId());
            Notification.show("Reserva realizada con éxito.");
        } catch (IllegalStateException e) {
            Notification.show(e.getMessage());
        }
    }

    private String formatDateTime(LocalDateTime dateTime) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
        return dateTime.format(formatter);
    }
}
