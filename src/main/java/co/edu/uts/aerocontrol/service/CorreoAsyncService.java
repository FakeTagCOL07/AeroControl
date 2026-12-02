package co.edu.uts.aerocontrol.service;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import co.edu.uts.aerocontrol.repository.NotificacionRepository;

/** Envia el correo en segundo plano para que la pantalla del usuario no espere al servidor SMTP. */
@Service
public class CorreoAsyncService {

    private final CorreoService correo;
    private final NotificacionRepository repo;

    public CorreoAsyncService(CorreoService correo, NotificacionRepository repo) {
        this.correo = correo;
        this.repo = repo;
    }

    @Async
    public void enviar(Long notificacionId, String destino, String asunto, String cuerpo) {
        if (correo.enviar(destino, asunto, cuerpo)) {
            repo.findById(notificacionId).ifPresent(n -> {
                n.setEnviadaPorCorreo(true);
                repo.save(n);
            });
        }
    }
}
