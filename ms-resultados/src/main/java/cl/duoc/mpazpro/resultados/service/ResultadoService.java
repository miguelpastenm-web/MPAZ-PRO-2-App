package cl.duoc.mpazpro.resultados.service;

import cl.duoc.mpazpro.resultados.dto.AprobacionResponse;
import cl.duoc.mpazpro.resultados.dto.ResultadoRequest;
import cl.duoc.mpazpro.resultados.exception.RecursoNoEncontradoException;
import cl.duoc.mpazpro.resultados.model.Resultado;
import cl.duoc.mpazpro.resultados.repository.ResultadoRepository;
import java.util.List;
import org.springframework.stereotype.Service;

/** Capa de negocio: coordina las operaciones y delega el acceso a datos en el repositorio. */
@Service
public class ResultadoService {

    static final int MINIMO_RESULTADOS = 2;
    static final double PROMEDIO_APROBACION = 60.0;

    private final ResultadoRepository repository;

    public ResultadoService(ResultadoRepository repository) {
        this.repository = repository;
    }

    public List<Resultado> listar(Integer estudianteId, Integer oaId) {
        if (estudianteId != null) {
            return repository.findByEstudianteFicticioId(estudianteId);
        }
        if (oaId != null) {
            return repository.findByOaId(oaId);
        }
        return repository.findAll();
    }

    public Resultado obtener(Integer id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("El resultado " + id + " no existe"));
    }

    public Resultado crear(ResultadoRequest request) {
        return repository.save(copiarDatos(new Resultado(), request));
    }

    public Resultado actualizar(Integer id, ResultadoRequest request) {
        Resultado existente = obtener(id);
        return repository.save(copiarDatos(existente, request));
    }

    public void eliminar(Integer id) {
        repository.delete(obtener(id));
    }

    /** Aprobado: al menos 2 resultados y promedio de puntaje >= 60. */
    public AprobacionResponse calcularAprobacion(Integer estudianteId, Integer oaId) {
        if (estudianteId == null || estudianteId <= 0) {
            throw new IllegalArgumentException("estudianteId debe ser un entero positivo");
        }
        if (oaId == null || oaId <= 0) {
            throw new IllegalArgumentException("oaId debe ser un entero positivo");
        }
        List<Resultado> resultados = repository.findByEstudianteFicticioIdAndOaId(estudianteId, oaId);
        int intentos = resultados.size();
        if (intentos == 0) {
            return new AprobacionResponse(estudianteId, oaId, 0, 0.0, false);
        }
        double promedio = resultados.stream().mapToInt(Resultado::getPuntaje).average().orElse(0.0);
        boolean aprobado = intentos >= MINIMO_RESULTADOS && promedio >= PROMEDIO_APROBACION;
        return new AprobacionResponse(estudianteId, oaId, intentos, Math.round(promedio * 100.0) / 100.0, aprobado);
    }

    private Resultado copiarDatos(Resultado destino, ResultadoRequest request) {
        destino.setEstudianteFicticioId(request.estudianteFicticioId());
        destino.setOaId(request.oaId());
        destino.setPuntaje(request.puntaje());
        destino.setIntentosUsados(request.intentosUsados());
        destino.setFechaRegistro(request.fechaRegistro());
        return destino;
    }
}
