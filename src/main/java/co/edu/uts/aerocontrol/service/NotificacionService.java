package co.edu.uts.aerocontrol.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import co.edu.uts.aerocontrol.model.Notificacion;
import co.edu.uts.aerocontrol.model.Usuario;
import co.edu.uts.aerocontrol.model.Vuelo;
import co.edu.uts.aerocontrol.repository.AsignacionTripulacionRepository;
import co.edu.uts.aerocontrol.repository.NotificacionRepository;
import co.edu.uts.aerocontrol.repository.UsuarioRepository;

// HU-09: la notificacion SIEMPRE se guarda; el correo es "best effort" y no rompe la operacion principal
@Service
public class NotificacionService {

    private final NotificacionRepository repo;
    private final UsuarioRepository usuarios;
    private final CorreoAsyncService correoAsync;
    private final AsignacionTripulacionRepository asignaciones;

    public NotificacionService(NotificacionRepository repo, UsuarioRepository usuarios, CorreoAsyncService correoAsync,
                               AsignacionTripulacionRepository asignaciones) {
        this.repo = repo;
        this.usuarios = usuarios;
        this.correoAsync = correoAsync;
        this.asignaciones = asignaciones;
    }

    /** Avisa a toda la tripulacion asignada al vuelo y al planificador que lo creo. */
    @Transactional
    public void notificarInvolucrados(Vuelo vuelo, String asunto, String mensaje) {
        notificarTripulacion(vuelo, asunto, mensaje, true);
    }

    /** Avisa a la tripulacion asignada y, opcionalmente, al planificador que creo el vuelo. */
    @Transactional
    public void notificarTripulacion(Vuelo vuelo, String asunto, String mensaje, boolean incluirCreador) {
        Set<Long> ids = new LinkedHashSet<>();
        asignaciones.findByVueloId(vuelo.getId()).forEach(a -> ids.add(a.getTripulante().getId()));
        if (incluirCreador) {
            ids.add(vuelo.getCreadoPor().getId());
        }
        ids.forEach(id -> notificar(id, vuelo, asunto, mensaje));
    }

    // ---------- panel de notificaciones del usuario (HU-09 / HU-10) ----------

    @Transactional(readOnly = true)
    public List<Notificacion> listar(Long usuarioId) {
        return repo.findByDestinatarioIdOrderByFechaDesc(usuarioId);
    }

    @Transactional(readOnly = true)
    public long noLeidas(Long usuarioId) {
        return repo.countByDestinatarioIdAndLeidaFalse(usuarioId);
    }

    @Transactional
    public void marcarLeida(Long notificacionId, Long usuarioId) {
        repo.findById(notificacionId)
                .filter(n -> n.getDestinatario().getId().equals(usuarioId))
                .ifPresent(n -> n.setLeida(true));
    }

    @Transactional
    public void marcarTodasLeidas(Long usuarioId) {
        repo.findByDestinatarioIdOrderByFechaDesc(usuarioId).stream()
                .filter(n -> !n.isLeida())
                .forEach(n -> n.setLeida(true));
    }

    @Transactional
    public Notificacion notificar(Long destinatarioId, Vuelo vuelo, String asunto, String mensaje) {
        Usuario destinatario = usuarios.findById(destinatarioId).orElseThrow();
        Notificacion n = new Notificacion();
        n.setDestinatario(destinatario);
        n.setVuelo(vuelo);
        n.setAsunto(recortar(asunto, 150));
        n.setMensaje(recortar(mensaje, 1000));
        n.setEnviadaPorCorreo(false);
        n = repo.save(n);

        // El correo sale en segundo plano y solo despues de confirmar la transaccion (no frena la pantalla)
        final Long id = n.getId();
        final String email = destinatario.getEmail();
        final String asuntoFinal = n.getAsunto();
        final String mensajeFinal = n.getMensaje();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    correoAsync.enviar(id, email, asuntoFinal, mensajeFinal);
                }
            });
        } else {
            correoAsync.enviar(id, email, asuntoFinal, mensajeFinal);
        }
        return n;
    }

    private String recortar(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max);
    }
}