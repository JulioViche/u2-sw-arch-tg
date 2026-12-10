using Microsoft.EntityFrameworkCore;

namespace ec.edu.monster.Datos;

// Entity Framework Core sobre el esquema EurekaBank existente (scripts de 03. BDD): se mapea, no se migra.
// Las operaciones de dinero con bloqueos UPDLOCK/HOLDLOCK siguen en ADO.NET (EurekaBankRepository).
public sealed class EurekaBankContext(DbContextOptions<EurekaBankContext> options) : DbContext(options)
{
    public DbSet<Cliente> Clientes => Set<Cliente>();
    public DbSet<Cuenta> Cuentas => Set<Cuenta>();
    public DbSet<Credencial> Credenciales => Set<Credencial>();
    public DbSet<Contador> Contadores => Set<Contador>();
    public DbSet<Sucursal> Sucursales => Set<Sucursal>();
    public DbSet<Establecimiento> Establecimientos => Set<Establecimiento>();
    public DbSet<SolicitudPagoQr> SolicitudesPagoQr => Set<SolicitudPagoQr>();
    public DbSet<CodigoQr> CodigosQr => Set<CodigoQr>();
    public DbSet<PagoQrRegistro> PagosQr => Set<PagoQrRegistro>();

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        modelBuilder.Entity<Cliente>(e =>
        {
            e.ToTable("Cliente");
            e.HasKey(c => c.Codigo);
            e.Property(c => c.Codigo).HasColumnName("chr_cliecodigo").HasColumnType("char(5)");
            e.Property(c => c.Paterno).HasColumnName("vch_cliepaterno").HasMaxLength(25);
            e.Property(c => c.Materno).HasColumnName("vch_cliematerno").HasMaxLength(25);
            e.Property(c => c.Nombre).HasColumnName("vch_clienombre").HasMaxLength(30);
            e.Property(c => c.Dni).HasColumnName("chr_cliedni").HasColumnType("char(8)");
            e.Property(c => c.Ciudad).HasColumnName("vch_clieciudad").HasMaxLength(30);
            e.Property(c => c.Direccion).HasColumnName("vch_cliedireccion").HasMaxLength(50);
            e.Property(c => c.Telefono).HasColumnName("vch_clietelefono").HasMaxLength(20);
            e.Property(c => c.Correo).HasColumnName("vch_clieemail").HasMaxLength(50);
            e.HasMany(c => c.Cuentas).WithOne().HasForeignKey(c => c.CodigoCliente);
        });

        modelBuilder.Entity<Cuenta>(e =>
        {
            e.ToTable("Cuenta");
            e.HasKey(c => c.Codigo);
            e.Property(c => c.Codigo).HasColumnName("chr_cuencodigo").HasColumnType("char(8)");
            e.Property(c => c.Moneda).HasColumnName("chr_monecodigo").HasColumnType("char(2)");
            e.Property(c => c.Sucursal).HasColumnName("chr_sucucodigo").HasColumnType("char(3)");
            e.Property(c => c.EmpleadoCreacion).HasColumnName("chr_emplcreacuenta").HasColumnType("char(4)");
            e.Property(c => c.CodigoCliente).HasColumnName("chr_cliecodigo").HasColumnType("char(5)");
            e.Property(c => c.Saldo).HasColumnName("dec_cuensaldo").HasColumnType("decimal(12,2)");
            e.Property(c => c.FechaCreacion).HasColumnName("dtt_cuenfechacreacion").HasColumnType("date");
            e.Property(c => c.Estado).HasColumnName("vch_cuenestado").HasMaxLength(15);
            e.Property(c => c.ContadorMovimientos).HasColumnName("int_cuencontmov");
            e.Property(c => c.Clave).HasColumnName("chr_cuenclave").HasColumnType("char(6)");
        });

        modelBuilder.Entity<Credencial>(e =>
        {
            e.ToTable("Credenciales");
            e.HasKey(c => c.Usuario);
            e.Property(c => c.Usuario).HasColumnName("usuario").HasMaxLength(30);
            e.Property(c => c.Contrasena).HasColumnName("contrasena").HasMaxLength(255);
            e.Property(c => c.CodigoCliente).HasColumnName("chr_cliecodigo").HasColumnType("char(5)");
            e.Property(c => c.Rol).HasColumnName("vch_rol").HasMaxLength(10);
        });

        modelBuilder.Entity<Contador>(e =>
        {
            e.ToTable("Contador");
            e.HasKey(c => c.Tabla);
            e.Property(c => c.Tabla).HasColumnName("vch_conttabla");
            e.Property(c => c.Item).HasColumnName("int_contitem");
        });

        modelBuilder.Entity<Sucursal>(e =>
        {
            e.ToTable("Sucursal");
            e.HasKey(s => s.Codigo);
            e.Property(s => s.Codigo).HasColumnName("chr_sucucodigo").HasColumnType("char(3)");
            e.Property(s => s.ContadorCuentas).HasColumnName("int_sucucontcuenta");
        });

        modelBuilder.Entity<Establecimiento>(e =>
        {
            e.ToTable("Establecimiento");
            e.HasKey(x => x.Id);
            e.Property(x => x.Id).HasColumnName("int_estid");
            e.Property(x => x.Nombre).HasColumnName("vch_estnombre");
            e.Property(x => x.Ruc).HasColumnName("vch_estruc");
            e.Property(x => x.CuentaReceptora).HasColumnName("chr_cuencodigo").HasColumnType("char(8)");
            e.Property(x => x.Estado).HasColumnName("vch_estestado");
            e.Property(x => x.Direccion).HasColumnName("vch_estdireccion");
            e.Property(x => x.Telefono).HasColumnName("vch_esttelefono");
            e.Property(x => x.Correo).HasColumnName("vch_estcorreo");
        });

        modelBuilder.Entity<CodigoQr>(e =>
        {
            e.ToTable("CodigoQR");
            e.HasKey(x => x.Id);
            e.Property(x => x.Id).HasColumnName("int_qrid");
            e.Property(x => x.IdEstablecimiento).HasColumnName("int_estid");
            e.Property(x => x.Token).HasColumnName("chr_qrtoken").HasColumnType("char(36)");
            e.Property(x => x.Estado).HasColumnName("vch_qrestado");
            e.Property(x => x.Creacion).HasColumnName("dtt_qrcreacion").ValueGeneratedOnAdd();
            e.Property(x => x.Expiracion).HasColumnName("dtt_qrexpiracion");
            e.HasOne(x => x.Establecimiento).WithMany().HasForeignKey(x => x.IdEstablecimiento);
        });

        modelBuilder.Entity<PagoQrRegistro>(e =>
        {
            e.ToTable("PagoQR");
            e.HasKey(x => x.Id);
            e.Property(x => x.Id).HasColumnName("int_pagoid");
            e.Property(x => x.Referencia).HasColumnName("vch_pagoreferencia");
            e.Property(x => x.CodigoCliente).HasColumnName("chr_cliecodigo").HasColumnType("char(5)");
            e.Property(x => x.CuentaOrigen).HasColumnName("chr_cuenorigen").HasColumnType("char(8)");
            e.Property(x => x.IdEstablecimiento).HasColumnName("int_estid");
            e.Property(x => x.Importe).HasColumnName("dec_pagoimporte").HasColumnType("decimal(12,2)");
            e.Property(x => x.Moneda).HasColumnName("vch_pagomoneda");
            e.Property(x => x.Estado).HasColumnName("vch_pagoestado");
            e.Property(x => x.Fecha).HasColumnName("dtt_pagofecha");
            e.HasOne(x => x.Establecimiento).WithMany().HasForeignKey(x => x.IdEstablecimiento);
        });

        modelBuilder.Entity<SolicitudPagoQr>(e =>
        {
            e.ToTable("SolicitudPagoQR");
            e.HasKey(x => x.Id);
            e.Property(x => x.Id).HasColumnName("int_solid");
            e.Property(x => x.Token).HasColumnName("chr_soltoken").HasColumnType("char(64)");
            e.Property(x => x.IdEstablecimiento).HasColumnName("int_estid");
            e.Property(x => x.Importe).HasColumnName("dec_solimporte").HasColumnType("decimal(12,2)");
            e.Property(x => x.Moneda).HasColumnName("vch_solmoneda").HasMaxLength(3);
            e.Property(x => x.Creacion).HasColumnName("dtt_solcreacion");
            e.Property(x => x.Expiracion).HasColumnName("dtt_solexpiracion");
            e.Property(x => x.Pagada).HasColumnName("bit_solpagada");
            e.Property(x => x.IdPago).HasColumnName("int_pagoid");
            e.HasOne(x => x.Establecimiento).WithMany().HasForeignKey(x => x.IdEstablecimiento);
        });
    }
}

public sealed class Cliente
{
    public string Codigo { get; set; } = "";
    public string Paterno { get; set; } = "";
    public string Materno { get; set; } = "";
    public string Nombre { get; set; } = "";
    public string Dni { get; set; } = "";
    public string Ciudad { get; set; } = "";
    public string Direccion { get; set; } = "";
    public string? Telefono { get; set; }
    public string? Correo { get; set; }
    public List<Cuenta> Cuentas { get; set; } = [];
    public string NombreCompleto => $"{Nombre.Trim()} {Paterno.Trim()} {Materno.Trim()}";
}

public sealed class Cuenta
{
    public string Codigo { get; set; } = "";
    public string Moneda { get; set; } = "";
    public string Sucursal { get; set; } = "";
    public string EmpleadoCreacion { get; set; } = "";
    public string CodigoCliente { get; set; } = "";
    public decimal Saldo { get; set; }
    public DateTime FechaCreacion { get; set; }
    public string Estado { get; set; } = "ACTIVO";
    public int ContadorMovimientos { get; set; }
    public string Clave { get; set; } = "";
}

public sealed class Credencial
{
    public string Usuario { get; set; } = "";
    public string Contrasena { get; set; } = "";
    public string? CodigoCliente { get; set; }
    public string Rol { get; set; } = "CLIENTE";
}

public sealed class Contador
{
    public string Tabla { get; set; } = "";
    public int Item { get; set; }
}

public sealed class Sucursal
{
    public string Codigo { get; set; } = "";
    public int ContadorCuentas { get; set; }
}

public sealed class Establecimiento
{
    public int Id { get; set; }
    public string Nombre { get; set; } = "";
    public string Ruc { get; set; } = "";
    public string CuentaReceptora { get; set; } = "";
    public string Estado { get; set; } = "";
    public string Direccion { get; set; } = "";
    public string? Telefono { get; set; }
    public string? Correo { get; set; }
}

public sealed class CodigoQr
{
    public int Id { get; set; }
    public int IdEstablecimiento { get; set; }
    public Establecimiento? Establecimiento { get; set; }
    public string Token { get; set; } = "";
    public string Estado { get; set; } = "ACTIVO";
    public DateTime Creacion { get; set; }
    public DateTime? Expiracion { get; set; }
}

/// <summary>Fila de dbo.PagoQR (solo lectura aquí: el pago se registra con bloqueos en EurekaBankRepository).</summary>
public sealed class PagoQrRegistro
{
    public int Id { get; set; }
    public string Referencia { get; set; } = "";
    public string CodigoCliente { get; set; } = "";
    public string CuentaOrigen { get; set; } = "";
    public int IdEstablecimiento { get; set; }
    public Establecimiento? Establecimiento { get; set; }
    public decimal Importe { get; set; }
    public string Moneda { get; set; } = "";
    public string Estado { get; set; } = "";
    public DateTime Fecha { get; set; }
}

public sealed class SolicitudPagoQr
{
    public int Id { get; set; }
    public string Token { get; set; } = "";
    public int IdEstablecimiento { get; set; }
    public Establecimiento? Establecimiento { get; set; }
    public decimal Importe { get; set; }
    public string Moneda { get; set; } = "";
    public DateTime Creacion { get; set; }
    public DateTime Expiracion { get; set; }
    public bool Pagada { get; set; }
    public int? IdPago { get; set; }
}
