package com.findimo.api.Service.Impl;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;
import com.findimo.api.Service.AlmacenFotosService;

import com.findimo.api.Dto.PropiedadRequestDto;
import com.findimo.api.Dto.CatalogosDto;
import com.findimo.api.Dto.OpcionCatalogoDto;
import com.findimo.api.Dto.PropiedadResponseDto;
import com.findimo.api.Entity.PropiedadEntity.LugarCercano;
import com.findimo.api.Entity.ImagenPropiedadEntity;
import com.findimo.api.Entity.PerfilArrendadorEntity;
import com.findimo.api.Entity.PropiedadEntity;
import com.findimo.api.Entity.ServicioEntity;
import com.findimo.api.Entity.UsuarioEntity;
import com.findimo.api.Repository.PerfilArrendadorRepository;
import com.findimo.api.Repository.PropiedadRepository;
import com.findimo.api.Repository.CatalogoPropiedadRepository;
import com.findimo.api.Repository.CatalogoPropiedadRepository.Opcion;
import com.findimo.api.Repository.ImagenPropiedadRepository;
import com.findimo.api.Repository.ResenaRepository;
import com.findimo.api.Repository.ServicioRepository;
import com.findimo.api.Repository.ResenaRepository.ValoracionPropiedad;
import com.findimo.api.Service.PropiedadService;
import com.findimo.api.Repository.SolicitudAlquilerRepository;

@Service
public class PropiedadServiceImpl implements PropiedadService {

	@Autowired
	private PropiedadRepository propiedadRepository;

	@Autowired
	private PerfilArrendadorRepository perfilArrendadorRepository;

	@Autowired
	private ResenaRepository resenaRepository;

	@Autowired
	private ImagenPropiedadRepository imagenRepository;

	@Autowired
	private AlmacenFotosService almacenFotos;

	@Autowired
	private CatalogoPropiedadRepository catalogo;

	@Autowired
	private ServicioRepository servicioRepository;

	@Autowired
	private SolicitudAlquilerRepository solicitudes;

	@Override
	@Transactional
	public PropiedadResponseDto crearPropiedad(PropiedadRequestDto request, List<MultipartFile> fotos) {

		PerfilArrendadorEntity perfilArrendador =
				perfilArrendadorRepository.getReferenceById(request.getIdPerfilArrendador());

		PropiedadEntity propiedad = new PropiedadEntity();

		propiedad.setEstado(request.getEstado());
		propiedad.setPerfilArrendador(perfilArrendador);
		aplicarDatos(propiedad, request);
		PropiedadEntity propiedadGuardada = propiedadRepository.save(propiedad);
		return guardarFotos(propiedadGuardada, fotos, List.of());
	}

	@Override
	@Transactional
	public PropiedadResponseDto actualizarPropiedad(Long idPropiedad, Long idArrendador,
			PropiedadRequestDto request, List<MultipartFile> fotos) {
		PropiedadEntity propiedad = propiedadRepository
				.bloquearPorIdYArrendador(idPropiedad, idArrendador)
				.orElse(null);
		if (propiedad == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND);
		}
		if (!Boolean.TRUE.equals(propiedad.getEstado())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "La vivienda está retirada.");
		}
		aplicarDatos(propiedad, request);
		List<ImagenPropiedadEntity> imagenes = imagenRepository
				.listarActivasOrdenadasPorPropiedad(idPropiedad);
		List<String> rutasRestantes = retirarFotos(imagenes, request.getFotosRetiradas());
		PropiedadResponseDto respuesta = guardarFotos(propiedad, fotos, rutasRestantes);
		boolean reservada = solicitudes.existeReserva(idPropiedad, "CONFIRMADA");
		respuesta.setReservada(reservada);
		return respuesta;
	}

	private List<String> retirarFotos(List<ImagenPropiedadEntity> imagenes, List<String> rutasRetiradas) {
		Set<String> rutasParaRetirar = new HashSet<>();
		if (rutasRetiradas != null) {
			rutasParaRetirar.addAll(rutasRetiradas);
		}
		List<ImagenPropiedadEntity> imagenesRestantes = new ArrayList<>();
		for (ImagenPropiedadEntity imagen : imagenes) {
			if (rutasParaRetirar.contains(imagen.getRutaImagen())) {
				imagen.setEstado(false);
				imagen.setPrincipal(false);
			} else {
				imagenesRestantes.add(imagen);
			}
		}

		if (!rutasParaRetirar.isEmpty() && !imagenesRestantes.isEmpty()) {
			ImagenPropiedadEntity primeraImagen = imagenesRestantes.get(0);
			primeraImagen.setPrincipal(true);
		}

		List<String> rutasRestantes = new ArrayList<>();
		for (ImagenPropiedadEntity imagen : imagenesRestantes) {
			rutasRestantes.add(imagen.getRutaImagen());
		}
		return rutasRestantes;
	}

	private void aplicarDatos(PropiedadEntity propiedad, PropiedadRequestDto request) {
		if (request.getTitulo() == null || request.getTitulo().isBlank()
				|| request.getDescripcion() == null || request.getDescripcion().isBlank()
				|| request.getPrecio() == null || request.getPrecio().signum() <= 0
				|| request.getHabitaciones() == null || request.getHabitaciones() < 1
				|| request.getDireccion() == null || request.getDireccion().isBlank()
				|| request.getDistrito() == null || request.getDistrito().isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Completa los datos obligatorios de la vivienda.");
		}
		propiedad.setTitulo(request.getTitulo().strip());
		propiedad.setDescripcion(request.getDescripcion().strip());
		propiedad.setPrecio(request.getPrecio());
		propiedad.setHabitaciones(request.getHabitaciones());
		BigDecimal area = request.getArea();
		if (area == null || area.signum() <= 0 || area.stripTrailingZeros().scale() > 2
				|| area.compareTo(new BigDecimal("999999.99")) > 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"El área es obligatoria y debe ser positiva, con hasta dos decimales.");
		}
		propiedad.setArea(area);
		propiedad.setDireccion(request.getDireccion().strip());
		propiedad.setDistrito(request.getDistrito().strip());
		Double latitud = request.getLatitud();
		Double longitud = request.getLongitud();
		if (latitud != null || longitud != null) {
			if (latitud == null || longitud == null
					|| !Double.isFinite(latitud) || !Double.isFinite(longitud)
					|| Math.abs(latitud) > 90 || Math.abs(longitud) > 180) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona una ubicación válida.");
			}
			propiedad.setLatitud(latitud);
			propiedad.setLongitud(longitud);
		}
		if (request.getEntorno() != null) {
			List<LugarCercano> entornoValidado = validarEntorno(request.getEntorno());
			propiedad.setEntorno(entornoValidado);
		}
		if (request.getServiciosPersonalizados() != null) {
			List<String> serviciosValidados = validarServiciosPersonalizados(request.getServiciosPersonalizados());
			propiedad.setServiciosPersonalizados(serviciosValidados);
		}
		aplicarCatalogos(propiedad, request);
	}

	private void aplicarCatalogos(PropiedadEntity propiedad, PropiedadRequestDto request) {
		boolean tipoEnviado = request.getTipoEnviado();
		Set<Integer> idsServiciosSolicitados = request.getIdsServicios();
		if (!tipoEnviado && idsServiciosSolicitados == null) {
			return;
		}

		CatalogosDto opciones = obtenerCatalogos();
		if (tipoEnviado) {
			actualizarTipoPropiedad(propiedad, request.getIdTipoPropiedad(), opciones.getTipos());
		}
		if (idsServiciosSolicitados != null) {
			actualizarServicios(propiedad, idsServiciosSolicitados, opciones.getServicios());
		}
	}

	@Override
	@Transactional(readOnly = true)
	public CatalogosDto obtenerCatalogos() {
		List<OpcionCatalogoDto> tipos = convertirOpciones(catalogo.listarTipos());
		List<OpcionCatalogoDto> servicios = convertirOpciones(catalogo.listarServicios());
		return new CatalogosDto(tipos, servicios);
	}

	private List<OpcionCatalogoDto> convertirOpciones(List<Opcion> opciones) {
		List<OpcionCatalogoDto> resultado = new ArrayList<>();
		for (Opcion opcion : opciones) {
			resultado.add(new OpcionCatalogoDto(opcion.getId(), opcion.getNombre()));
		}
		return resultado;
	}

	private void actualizarTipoPropiedad(PropiedadEntity propiedad, Integer idTipo, List<OpcionCatalogoDto> tiposActivos) {
		if (idTipo != null && !idTipo.equals(propiedad.getIdTipoPropiedad())) {
			boolean tipoDisponible = false;
			for (OpcionCatalogoDto opcion : tiposActivos) {
				if (opcion.getId().equals(idTipo)) {
					tipoDisponible = true;
					break;
				}
			}
			if (!tipoDisponible) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El tipo de propiedad no está disponible.");
			}
		}
		propiedad.setIdTipoPropiedad(idTipo);
	}

	private void actualizarServicios(PropiedadEntity propiedad, Set<Integer> idsSolicitados, List<OpcionCatalogoDto> serviciosActivos) {
		Set<Integer> idsActuales = propiedad.getIdsServicios();
		Set<Integer> idsPermitidos = new HashSet<>(idsActuales);
		for (OpcionCatalogoDto servicioActivo : serviciosActivos) {
			idsPermitidos.add(servicioActivo.getId());
		}
		if (!idsPermitidos.containsAll(idsSolicitados)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Algún servicio no está disponible.");
		}

		Set<ServicioEntity> servicios = propiedad.getServicios();
		List<ServicioEntity> serviciosParaRetirar = new ArrayList<>();
		for (ServicioEntity servicio : servicios) {
			if (!idsSolicitados.contains(servicio.getIdServicio())) {
				serviciosParaRetirar.add(servicio);
			}
		}
		servicios.removeAll(serviciosParaRetirar);

		for (Integer idServicio : idsSolicitados) {
			if (!idsActuales.contains(idServicio)) {
				ServicioEntity servicio = servicioRepository.getReferenceById(idServicio);
				servicios.add(servicio);
			}
		}
	}

	private PropiedadResponseDto guardarFotos(PropiedadEntity propiedad, List<MultipartFile> fotos, List<String> existentes) {
		if (fotos.isEmpty() && existentes.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La vivienda requiere al menos una foto.");
		}
		List<String> rutasNuevas = almacenFotos.guardar(fotos);
		for (int posicion = 0; posicion < rutasNuevas.size(); posicion++) {
			ImagenPropiedadEntity imagen = new ImagenPropiedadEntity();
			imagen.setPropiedad(propiedad);
			imagen.setRutaImagen(rutasNuevas.get(posicion));
			boolean esFotoPrincipal = existentes.isEmpty() && posicion == 0;
			imagen.setPrincipal(esFotoPrincipal);
			imagenRepository.save(imagen);
		}
		List<String> rutas = new ArrayList<>(existentes);
		rutas.addAll(rutasNuevas);
		PropiedadResponseDto respuesta = convertir(propiedad);
		respuesta.setImagenes(rutas);
		return respuesta;
	}

	private List<LugarCercano> validarEntorno(List<LugarCercano> lugares) {
		if (lugares == null || lugares.isEmpty()) {
			return List.of();
		}

		if (lugares.size() > 30) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Puedes agregar hasta 30 lugares cercanos.");
		}
		List<LugarCercano> entornoValidado = new ArrayList<>();
		for (LugarCercano lugar : lugares) {
			if (lugar == null || lugar.getTipo() == null
					|| lugar.getMinutos() == null || lugar.getMinutos() < 1 || lugar.getMinutos() > 1440
					|| (lugar.getNombre() != null && lugar.getNombre().length() > 120)) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
						"Cada lugar debe tener una categoría y entre 1 y 1440 minutos.");
			}
			String nombre = lugar.getNombre();
			if (nombre != null) {
				nombre = nombre.strip();
				if (nombre.isEmpty()) {
					nombre = null;
				}
			}
			String categoria = null;
			if (lugar.getTipo() == LugarCercano.Tipo.PERSONALIZADO) {
				categoria = lugar.getCategoria();
				if (categoria != null) {
					categoria = categoria.strip();
				}
				if (categoria == null || categoria.isEmpty() || categoria.length() > 60) {
					throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indica una categoría de hasta 60 caracteres.");
				}
			}
			LugarCercano lugarValidado = new LugarCercano(lugar.getTipo(), nombre, lugar.getMinutos(), categoria);
			entornoValidado.add(lugarValidado);
		}
		return entornoValidado;
	}

	private List<String> validarServiciosPersonalizados(List<String> servicios) {
		if (servicios.size() > 30) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Puedes agregar hasta 30 servicios personalizados.");
		}

		List<String> serviciosValidados = new ArrayList<>();
		for (String servicio : servicios) {
			if (servicio == null || servicio.isBlank() || servicio.strip().length() > 80) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cada servicio debe tener un nombre de hasta 80 caracteres.");
			}
			String nombre = servicio.strip();
			if (!serviciosValidados.contains(nombre)) {
				serviciosValidados.add(nombre);
			}
		}
		return serviciosValidados;
	}

	@Override
	@Transactional
	public void cambiarEstadoPropio(Long idPropiedad, Long idArrendador, boolean activo) {
		PropiedadEntity propiedad = propiedadRepository.bloquearPorIdYArrendador(idPropiedad, idArrendador)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		if (Boolean.TRUE.equals(propiedad.getEstado()) == activo) return;
		if (activo && !propiedad.isDesactivadaPorArrendador()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "La vivienda fue retirada por administración.");
		}
		propiedad.setEstado(activo);
		propiedad.setDesactivadaPorArrendador(!activo);
	}

	@Override
	@Transactional(readOnly = true)
	public List<PropiedadResponseDto> listarDelArrendador(Long idArrendador) {
		return convertirListado(propiedadRepository.listarDelArrendador(idArrendador));
	}

	@Override
	@Transactional(readOnly = true)
	public List<PropiedadResponseDto> obtenerTodas() {
		return convertirListado(propiedadRepository.listarActivas());
	}

	private List<PropiedadResponseDto> convertirListado(List<PropiedadEntity> propiedades) {
		if (propiedades.isEmpty()) return List.of();

		List<ValoracionPropiedad> valoraciones = resenaRepository.resumirResenasPorPropiedad();
		Map<Long, ValoracionPropiedad> valoracionPorPropiedad = new HashMap<>();
		for (ValoracionPropiedad valoracion : valoraciones) {
			valoracionPorPropiedad.put(valoracion.getIdPropiedad(), valoracion);
		}

		List<ImagenPropiedadEntity> imagenes = imagenRepository.listarActivasOrdenadas();
		Map<Long, List<String>> rutasPorPropiedad = new HashMap<>();
		for (ImagenPropiedadEntity imagen : imagenes) {
			Long idPropiedad = imagen.getPropiedad().getIdPropiedad();
			List<String> rutas = rutasPorPropiedad.get(idPropiedad);
			if (rutas == null) {
				rutas = new ArrayList<>();
				rutasPorPropiedad.put(idPropiedad, rutas);
			}
			rutas.add(imagen.getRutaImagen());
		}

		Set<Long> idsReservadas = new HashSet<>(solicitudes.idsPropiedadesPorReserva("CONFIRMADA"));
		List<PropiedadResponseDto> propiedadesDto = new ArrayList<>();

		for (PropiedadEntity propiedad : propiedades) {

			PropiedadResponseDto dto = convertir(propiedad);
			Long idPropiedad = propiedad.getIdPropiedad();
			boolean reservada = idsReservadas.contains(idPropiedad);
			List<String> rutas = rutasPorPropiedad.getOrDefault(idPropiedad, List.of());
			dto.setReservada(reservada);
			dto.setImagenes(rutas);

			ValoracionPropiedad valoracion = valoracionPorPropiedad.get(idPropiedad);
			if (valoracion != null) {
				dto.setCalificacion(valoracion.getCalificacion());
				dto.setTotalResenas(valoracion.getTotalResenas());
			}

			propiedadesDto.add(dto);
		}

		return propiedadesDto;
	}

	private PropiedadResponseDto convertir(PropiedadEntity propiedad) {
		PropiedadResponseDto dto = new PropiedadResponseDto();
		dto.setIdPropiedad(propiedad.getIdPropiedad());
		dto.setTitulo(propiedad.getTitulo());
		dto.setDescripcion(propiedad.getDescripcion());
		dto.setPrecio(propiedad.getPrecio());
		dto.setHabitaciones(propiedad.getHabitaciones());
		dto.setArea(propiedad.getArea());
		dto.setIdTipoPropiedad(propiedad.getIdTipoPropiedad());
		dto.setIdsServicios(Set.copyOf(propiedad.getIdsServicios()));
		dto.setDireccion(propiedad.getDireccion());
		dto.setDistrito(propiedad.getDistrito());
		dto.setLatitud(propiedad.getLatitud());
		dto.setLongitud(propiedad.getLongitud());
		dto.setEstado(propiedad.getEstado());
		dto.setDesactivadaPorArrendador(propiedad.isDesactivadaPorArrendador());

		List<LugarCercano> entorno = propiedad.getEntorno();
		if (entorno == null) {
			entorno = List.of();
		}
		dto.setEntorno(entorno);

		List<String> serviciosPersonalizados = propiedad.getServiciosPersonalizados();
		if (serviciosPersonalizados == null) {
			serviciosPersonalizados = List.of();
		}
		dto.setServiciosPersonalizados(serviciosPersonalizados);

		PerfilArrendadorEntity arrendador = propiedad.getPerfilArrendador();
		if (arrendador != null) {
			dto.setIdPerfilArrendador(arrendador.getIdPerfilArrendador());
			UsuarioEntity usuario = arrendador.getUsuario();
			if (usuario != null) {
				String nombre = usuario.getNombre();
				if (nombre == null) {
					nombre = "";
				}
				String apellido = usuario.getApellido();
				if (apellido == null) {
					apellido = "";
				}
				String nombreCompleto = (nombre + " " + apellido).strip();
				dto.setArrendadorNombre(nombreCompleto);
			}
		}
		return dto;
	}
}
