package com.findimo.api.Entity;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "tm_propiedad", schema = "findimo")
public class PropiedadEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "IDPROPIEDAD")
	private Long idPropiedad;

	@Column(name = "TITULO")
	private String titulo;

	@Column(name = "DESCRIPCION", columnDefinition = "TEXT")
	private String descripcion;

	@Column(name = "PRECIO")
	private BigDecimal precio;

	@Column(name = "HABITACIONES")
	private Integer habitaciones;

	@Column(name = "area_m2", precision = 8, scale = 2)
	private BigDecimal area;

	@Column(name = "DIRECCION")
	private String direccion;
	private Double latitud;
	private Double longitud;

	@Column(name = "DISTRITO")
	private String distrito;

	@Column(name = "ESTADO")
	private Boolean estado;

	@Column(name = "desactivada_por_arrendador", nullable = false)
	private boolean desactivadaPorArrendador;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "entorno", columnDefinition = "jsonb")
	private List<LugarCercano> entorno;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "servicios_personalizados", columnDefinition = "jsonb")
	private List<String> serviciosPersonalizados = List.of();

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "idPerfilArrendador", referencedColumnName = "idPerfilArrendador")
	private PerfilArrendadorEntity perfilArrendador;

	@Column(name = "idtipopropiedad")
	private Integer idTipoPropiedad;

	@ManyToMany
	@JoinTable(name = "tt_propiedad_servicio", schema = "findimo",
			joinColumns = @JoinColumn(name = "idpropiedad"),
			inverseJoinColumns = @JoinColumn(name = "idservicio"))
	private Set<ServicioEntity> servicios = new HashSet<>();

	public PropiedadEntity() {
	}

	public Long getIdPropiedad() {
		return idPropiedad;
	}

	public void setIdPropiedad(Long idPropiedad) {
		this.idPropiedad = idPropiedad;
	}

	public String getTitulo() {
		return titulo;
	}

	public void setTitulo(String titulo) {
		this.titulo = titulo;
	}

	public String getDescripcion() {
		return descripcion;
	}

	public void setDescripcion(String descripcion) {
		this.descripcion = descripcion;
	}

	public BigDecimal getPrecio() {
		return precio;
	}

	public void setPrecio(BigDecimal precio) {
		this.precio = precio;
	}

	public BigDecimal getArea() {
		return area;
	}

	public void setArea(BigDecimal area) {
		this.area = area;
	}

	public Integer getHabitaciones() {
		return habitaciones;
	}

	public void setHabitaciones(Integer habitaciones) {
		this.habitaciones = habitaciones;
	}

	public Double getLatitud() {
		return latitud;
	}

	public void setLatitud(Double latitud) {
		this.latitud = latitud;
	}

	public Double getLongitud() {
		return longitud;
	}

	public void setLongitud(Double longitud) {
		this.longitud = longitud;
	}

	public String getDireccion() {
		return direccion;
	}

	public void setDireccion(String direccion) {
		this.direccion = direccion;
	}

	public String getDistrito() {
		return distrito;
	}

	public void setDistrito(String distrito) {
		this.distrito = distrito;
	}

	public boolean isDesactivadaPorArrendador() {
		return desactivadaPorArrendador;
	}

	public void setDesactivadaPorArrendador(boolean desactivadaPorArrendador) {
		this.desactivadaPorArrendador = desactivadaPorArrendador;
	}

	public Boolean getEstado() {
		return estado;
	}

	public void setEstado(Boolean estado) {
		this.estado = estado;
	}

	public Set<Integer> getIdsServicios() {return servicios.stream().map(ServicioEntity::getIdServicio).collect(Collectors.toSet());}

	@JsonIgnore
	public Set<ServicioEntity> getServicios() {
		return servicios;
	}

	public PerfilArrendadorEntity getPerfilArrendador() {
		return perfilArrendador;
	}

	public void setPerfilArrendador(PerfilArrendadorEntity perfilArrendador) {
		this.perfilArrendador = perfilArrendador;
	}

	public List<LugarCercano> getEntorno() {
		return entorno;
	}

	public void setEntorno(List<LugarCercano> entorno) {
		this.entorno = entorno;
	}

	public List<String> getServiciosPersonalizados() {
		return serviciosPersonalizados;
	}

	public void setServiciosPersonalizados(List<String> serviciosPersonalizados) {this.serviciosPersonalizados = serviciosPersonalizados;}

	public Integer getIdTipoPropiedad() {return idTipoPropiedad;}

	public void setIdTipoPropiedad(Integer idTipoPropiedad) {
		this.idTipoPropiedad = idTipoPropiedad;
	}

	// Datos de cada lugar en la lista de entorno.
	public static class LugarCercano {

		private Tipo tipo;
		private String nombre;
		private Integer minutos;
		private String categoria;

		public LugarCercano() {
		}

		public LugarCercano(Tipo tipo, String nombre, Integer minutos, String categoria) {
			this.tipo = tipo;
			this.nombre = nombre;
			this.minutos = minutos;
			this.categoria = categoria;
		}

		public Tipo getTipo() {
			return tipo;
		}

		public void setTipo(Tipo tipo) {
			this.tipo = tipo;
		}

		public String getNombre() {
			return nombre;
		}

		public void setNombre(String nombre) {
			this.nombre = nombre;
		}

		public Integer getMinutos() {
			return minutos;
		}

		public void setMinutos(Integer minutos) {
			this.minutos = minutos;
		}

		public String getCategoria() {
			return categoria;
		}

		public void setCategoria(String categoria) {
			this.categoria = categoria;
		}

		@Override
		public boolean equals(Object objeto) {
			if (!(objeto instanceof LugarCercano lugar)) {
				return false;
			}
			return tipo == lugar.tipo
					&& Objects.equals(nombre, lugar.nombre)
					&& Objects.equals(minutos, lugar.minutos)
					&& Objects.equals(categoria, lugar.categoria);
		}

		@Override
		public int hashCode() {
			return Objects.hash(tipo, nombre, minutos, categoria);
		}

		public enum Tipo {
			UNIVERSIDAD, MERCADO, BODEGA, PARQUE, SEGURIDAD, TRANSPORTE, PERSONALIZADO
		}
	}
}
