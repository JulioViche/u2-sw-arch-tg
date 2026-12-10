using System.ComponentModel.DataAnnotations;

namespace EurekaBank.ClienteWeb.Modelos;

public sealed class LoginViewModel
{
    [Required(ErrorMessage = "Ingrese el usuario."), StringLength(30, MinimumLength = 1)]
    public string Usuario { get; set; } = string.Empty;

    [Required(ErrorMessage = "Ingrese la contraseña."), StringLength(1024, MinimumLength = 1)]
    public string Contrasena { get; set; } = string.Empty;
}
