package co.edu.uts.aerocontrol.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import co.edu.uts.aerocontrol.model.Auditoria;
import co.edu.uts.aerocontrol.repository.AuditoriaRepository;
import co.edu.uts.aerocontrol.repository.UsuarioRepository;

@Service
public class AuditoriaService {

    private final AuditoriaRepository repo;
    private final UsuarioRepository usuarios;

    public AuditoriaService(AuditoriaRepository repo, UsuarioRepository usuarios) {
        this.repo = repo;
        this.usuarios = usuarios;
    }

    /** usuarioId puede ser null (por ejemplo, un login fallido). */
    public void registrar(Long usuarioId, String accion, String entidad, String detalle) {
        Auditoria a = new Auditoria();
        if (usuarioId != null) {
            a.setUsuario(usuarios.getReferenceById(usuarioId));
        }
        a.setAccion(recortar(accion, 80));
        a.setEntidad(recortar(entidad, 80));
        a.setDetalle(recortar(detalle, 500));
        repo.save(a);
    }

    public Page<Auditoria> pagina(int page, int size) {
        return repo.findAll(PageRequest.of(Math.max(page, 0), size, Sort.by(Sort.Direction.DESC, "fecha", "id")));
    }

    public List<Auditoria> ultimos(int n) {
        return pagina(0, n).getContent();
    }

    private String recortar(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}