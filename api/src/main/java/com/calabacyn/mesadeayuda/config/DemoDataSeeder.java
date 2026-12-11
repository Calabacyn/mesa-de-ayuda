package com.calabacyn.mesadeayuda.config;

import com.calabacyn.mesadeayuda.model.AppUser;
import com.calabacyn.mesadeayuda.model.Ticket;
import com.calabacyn.mesadeayuda.model.TicketComment;
import com.calabacyn.mesadeayuda.model.TicketEvent;
import com.calabacyn.mesadeayuda.model.enums.Category;
import com.calabacyn.mesadeayuda.model.enums.Priority;
import com.calabacyn.mesadeayuda.model.enums.Role;
import com.calabacyn.mesadeayuda.model.enums.TicketStatus;
import com.calabacyn.mesadeayuda.repository.AppUserRepository;
import com.calabacyn.mesadeayuda.repository.TicketCommentRepository;
import com.calabacyn.mesadeayuda.repository.TicketEventRepository;
import com.calabacyn.mesadeayuda.repository.TicketRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Carga usuarios y tickets de demostración si la base está vacía (app.seed-demo=true).
 * Las fechas son relativas al momento de arranque, así la demo siempre muestra plazos
 * en curso, en riesgo y vencidos.
 */
@Component
@ConditionalOnProperty(name = "app.seed-demo", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    /** Contraseña pública de las cuentas de demostración (figura en el README). */
    static final String DEMO_PASSWORD = "demo1234";

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final AppUserRepository users;
    private final TicketRepository tickets;
    private final TicketCommentRepository comments;
    private final TicketEventRepository events;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public DemoDataSeeder(AppUserRepository users, TicketRepository tickets, TicketCommentRepository comments,
                          TicketEventRepository events, PasswordEncoder passwordEncoder, Clock clock) {
        this.users = users;
        this.tickets = tickets;
        this.comments = comments;
        this.events = events;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() > 0) {
            return;
        }
        String hash = passwordEncoder.encode(DEMO_PASSWORD);
        AppUser martina = users.save(new AppUser("Martina Gómez", "usuario@demo.com", hash, Role.USER));
        AppUser diego = users.save(new AppUser("Diego Fernández", "diego@demo.com", hash, Role.USER));
        AppUser lucia = users.save(new AppUser("Lucía Romero", "agente@demo.com", hash, Role.AGENT));
        AppUser tomas = users.save(new AppUser("Tomás Acosta", "tomas@demo.com", hash, Role.AGENT));

        Instant now = Instant.now(clock);
        List<Seed> seeds = List.of(
                // Activos, en distintos puntos de sus plazos
                new Seed("No puedo iniciar sesión en el sistema de facturación", "Desde esta mañana me dice 'usuario bloqueado' al ingresar.", Category.ACCESS, Priority.CRITICAL, martina, null, TicketStatus.OPEN, 0.5, null, null),
                new Seed("Se cayó la conexión a internet en el piso 3", "Ninguna PC del sector administración tiene internet. El router muestra la luz roja.", Category.NETWORK, Priority.CRITICAL, diego, lucia, TicketStatus.IN_PROGRESS, 3.2, 0.4, null),
                new Seed("La impresora de recepción imprime en blanco", "Sale la hoja pero sin nada impreso. Ya cambiamos el tóner.", Category.HARDWARE, Priority.HIGH, martina, tomas, TicketStatus.IN_PROGRESS, 6.0, 1.5, null),
                new Seed("Excel se cierra al abrir planillas grandes", "Con archivos de más de 20 MB el programa se cierra sin mensaje.", Category.SOFTWARE, Priority.MEDIUM, diego, lucia, TicketStatus.WAITING_USER, 30.0, 4.0, null),
                new Seed("Alta de usuario para nueva empleada", "Ingresa el lunes Carla Méndez a Compras. Necesita mail, VPN y acceso al ERP.", Category.ACCESS, Priority.MEDIUM, martina, null, TicketStatus.OPEN, 20.0, null, null),
                new Seed("La notebook tarda 10 minutos en encender", "Desde la última actualización de Windows el arranque es muy lento.", Category.HARDWARE, Priority.LOW, diego, null, TicketStatus.OPEN, 60.0, null, null),
                new Seed("No llegan los mails con adjuntos", "Los clientes dicen que nos enviaron facturas y no las recibimos.", Category.SOFTWARE, Priority.HIGH, martina, null, TicketStatus.OPEN, 5.0, null, null),
                new Seed("Wi-Fi de la sala de reuniones muy lento", "Las videollamadas se cortan en la sala grande.", Category.NETWORK, Priority.MEDIUM, diego, tomas, TicketStatus.IN_PROGRESS, 50.0, 20.0, null),
                new Seed("Restablecer contraseña de la VPN", "Me venció la contraseña y no puedo trabajar desde casa.", Category.ACCESS, Priority.HIGH, martina, lucia, TicketStatus.IN_PROGRESS, 2.0, 0.5, null),
                new Seed("Instalar software de diseño en la PC de marketing", "Necesitamos el programa de edición de imágenes con licencia.", Category.SOFTWARE, Priority.LOW, diego, tomas, TicketStatus.WAITING_USER, 70.0, 30.0, null),
                new Seed("El monitor parpadea", "El segundo monitor parpadea cada pocos minutos.", Category.HARDWARE, Priority.MEDIUM, martina, null, TicketStatus.OPEN, 80.0, null, null),
                new Seed("Error al generar el reporte mensual de ventas", "El sistema muestra 'timeout' al exportar el reporte de noviembre.", Category.SOFTWARE, Priority.HIGH, diego, lucia, TicketStatus.IN_PROGRESS, 30.0, 3.0, null),
                new Seed("Pedido de mouse y teclado nuevos", "El teclado tiene teclas que no responden.", Category.HARDWARE, Priority.LOW, martina, null, TicketStatus.OPEN, 10.0, null, null),
                new Seed("No puedo acceder a la carpeta compartida de RR. HH.", "Me dice 'acceso denegado' desde ayer.", Category.ACCESS, Priority.MEDIUM, diego, tomas, TicketStatus.IN_PROGRESS, 26.0, 22.0, null),
                // Resueltos y cerrados, para los indicadores del tablero
                new Seed("Configurar la firma de correo", "Necesito la firma institucional en Outlook.", Category.SOFTWARE, Priority.LOW, martina, lucia, TicketStatus.CLOSED, 200.0, 5.0, 30.0),
                new Seed("La PC no reconoce el pendrive", "Ningún puerto USB detecta dispositivos.", Category.HARDWARE, Priority.MEDIUM, diego, tomas, TicketStatus.CLOSED, 180.0, 6.0, 40.0),
                new Seed("Usuario bloqueado en el ERP", "Me bloqueé por intentos fallidos.", Category.ACCESS, Priority.HIGH, martina, lucia, TicketStatus.CLOSED, 150.0, 1.0, 3.0),
                new Seed("Sin internet en el depósito", "El access point del depósito no responde.", Category.NETWORK, Priority.CRITICAL, diego, tomas, TicketStatus.CLOSED, 140.0, 0.5, 2.5),
                new Seed("Actualizar el antivirus en recepción", "Aparece un aviso de licencia vencida.", Category.SOFTWARE, Priority.MEDIUM, martina, lucia, TicketStatus.CLOSED, 120.0, 10.0, 50.0),
                new Seed("Cambiar el cable de red del puesto 12", "La conexión se corta si se mueve el cable.", Category.NETWORK, Priority.LOW, diego, tomas, TicketStatus.CLOSED, 110.0, 60.0, 140.0),
                new Seed("La cámara no funciona en las videollamadas", "La aplicación de videollamadas no detecta la cámara.", Category.HARDWARE, Priority.MEDIUM, martina, lucia, TicketStatus.CLOSED, 100.0, 30.0, 90.0),
                new Seed("Acceso al sistema de turnos para la nueva sede", "Tres personas de la nueva sede necesitan usuario.", Category.ACCESS, Priority.HIGH, diego, tomas, TicketStatus.CLOSED, 90.0, 5.0, 30.0),
                new Seed("El sistema de facturación muestra precios viejos", "Después de la actualización de precios se ven los anteriores.", Category.SOFTWARE, Priority.CRITICAL, martina, lucia, TicketStatus.CLOSED, 75.0, 2.0, 6.0),
                new Seed("Ruido fuerte en la PC de contaduría", "El ventilador hace mucho ruido.", Category.HARDWARE, Priority.LOW, diego, tomas, TicketStatus.RESOLVED, 40.0, 20.0, 35.0),
                new Seed("Recuperar un archivo borrado de la carpeta compartida", "Se borró por error la planilla de stock de ayer.", Category.OTHER, Priority.HIGH, martina, lucia, TicketStatus.RESOLVED, 12.0, 1.0, 6.0),
                new Seed("La impresora de la oficina 2 no aparece en la red", "No figura en la lista de impresoras.", Category.NETWORK, Priority.MEDIUM, diego, tomas, TicketStatus.CLOSED, 60.0, 4.0, 20.0),
                new Seed("Pedido duplicado: alta de usuario de Carla Méndez", "Mismo pedido que el ticket de alta de la nueva empleada.", Category.ACCESS, Priority.LOW, diego, lucia, TicketStatus.CLOSED, 19.0, null, null),
                new Seed("Configurar doble factor en el correo", "Quiero activar la verificación en dos pasos.", Category.ACCESS, Priority.LOW, martina, tomas, TicketStatus.CLOSED, 220.0, 30.0, 100.0),
                new Seed("El proyector de la sala grande no enciende", "No prende ninguna luz al conectarlo.", Category.HARDWARE, Priority.MEDIUM, diego, lucia, TicketStatus.CLOSED, 160.0, 8.0, 60.0),
                new Seed("Lentitud general del sistema de stock", "Las búsquedas tardan más de 30 segundos.", Category.SOFTWARE, Priority.HIGH, martina, tomas, TicketStatus.CLOSED, 130.0, 6.0, 30.0)
        );

        for (Seed s : seeds) {
            create(s, now);
        }
        log.info("Datos de demostración cargados: {} usuarios, {} tickets", users.count(), tickets.count());
    }

    private void create(Seed s, Instant now) {
        Instant created = now.minus(hours(s.hoursAgo()));
        Ticket t = tickets.save(new Ticket(s.title(), s.description(), s.category(), s.priority(), s.requester(), created));
        events.save(new TicketEvent(t, s.requester(), "created", null, TicketStatus.OPEN.name(), created));

        if (s.assignee() != null && s.firstResponseAfterHours() != null) {
            Instant responded = created.plus(hours(s.firstResponseAfterHours()));
            t.setAssignee(s.assignee());
            t.setFirstResponseAt(responded);
            events.save(new TicketEvent(t, s.assignee(), "assignee", null, s.assignee().getName(), responded));
            events.save(new TicketEvent(t, s.assignee(), "status", TicketStatus.OPEN.name(), TicketStatus.IN_PROGRESS.name(), responded));
            comments.save(new TicketComment(t, s.assignee(),
                    "Hola, " + firstName(s.requester()) + ". Ya estoy revisando el caso, te aviso en cuanto tenga novedades.",
                    false, responded));
            t.setStatus(TicketStatus.IN_PROGRESS);
        }

        switch (s.status()) {
            case WAITING_USER -> {
                Instant asked = t.getFirstResponseAt().plus(Duration.ofMinutes(30));
                comments.save(new TicketComment(t, s.assignee(), "¿Me podés pasar una captura del error y desde qué equipo lo ves?", false, asked));
                events.save(new TicketEvent(t, s.assignee(), "status", TicketStatus.IN_PROGRESS.name(), TicketStatus.WAITING_USER.name(), asked));
                t.setStatus(TicketStatus.WAITING_USER);
            }
            case IN_PROGRESS -> comments.save(new TicketComment(t, s.assignee(),
                    "Nota interna: revisar si hay otros casos parecidos en el mismo sector.", true,
                    t.getFirstResponseAt().plus(Duration.ofMinutes(10))));
            case RESOLVED, CLOSED -> {
                if (s.resolvedAfterHours() != null) {
                    Instant resolved = created.plus(hours(s.resolvedAfterHours()));
                    comments.save(new TicketComment(t, s.assignee(), "Quedó solucionado. Si vuelve a pasar, respondé este ticket.", false, resolved));
                    events.save(new TicketEvent(t, s.assignee(), "status", TicketStatus.IN_PROGRESS.name(), TicketStatus.RESOLVED.name(), resolved));
                    t.setResolvedAt(resolved);
                    t.setStatus(TicketStatus.RESOLVED);
                }
                if (s.status() == TicketStatus.CLOSED) {
                    Instant closed = s.resolvedAfterHours() != null
                            ? t.getResolvedAt().plus(Duration.ofHours(2))
                            : created.plus(Duration.ofMinutes(45));
                    AppUser closer = s.resolvedAfterHours() != null ? s.requester() : s.assignee();
                    if (s.resolvedAfterHours() == null) {
                        t.setAssignee(s.assignee());
                        comments.save(new TicketComment(t, s.assignee(), "Lo cierro porque está duplicado con el pedido de alta de Carla Méndez.", false, closed));
                    }
                    events.save(new TicketEvent(t, closer, "status", t.getStatus().name(), TicketStatus.CLOSED.name(), closed));
                    t.setClosedAt(closed);
                    t.setStatus(TicketStatus.CLOSED);
                }
            }
            default -> { }
        }
    }

    private static Duration hours(double h) {
        return Duration.ofMinutes(Math.round(h * 60));
    }

    private static String firstName(AppUser user) {
        return user.getName().split(" ")[0];
    }

    private record Seed(String title, String description, Category category, Priority priority,
                        AppUser requester, AppUser assignee, TicketStatus status,
                        double hoursAgo, Double firstResponseAfterHours, Double resolvedAfterHours) {
    }
}
