function validarFormulario() {
    // Capturamos los elementos usando los nombres del formulario MVC (.NET):
    // Nombre, Apellido, ProgLeng y Foto (equivale al formulario del ServletController).
    let nombre = document.querySelector('input[name="Nombre"]').value;
    let apellido = document.querySelector('input[name="Apellido"]').value;
    let lenguajes = document.querySelectorAll('input[name="ProgLeng"]');
    let foto = document.querySelector('select[name="Foto"]').value;

    // Expresión regular para permitir solo letras y espacios
    let regexLetras = /^[a-zA-ZáéíóúÁÉÍÓÚñÑ\s]+$/;

    // 1. Validar Nombre
    if (nombre.trim() === "") {
        alert("Por favor, ingrese sus nombres.");
        return false;
    } else if (!regexLetras.test(nombre)) {
        alert("El campo 'Nombres' no es válido. Solo se permiten letras.");
        return false;
    }

    // 2. Validar Apellido
    if (apellido.trim() === "") {
        alert("Por favor, ingrese sus apellidos.");
        return false;
    } else if (!regexLetras.test(apellido)) {
        alert("El campo 'Apellidos' no es válido. Solo se permiten letras.");
        return false;
    }

    // 3. Validar que al menos un checkbox esté seleccionado
    let lenguajeSeleccionado = false;
    for (let i = 0; i < lenguajes.length; i++) {
        if (lenguajes[i].checked) {
            lenguajeSeleccionado = true;
            break;
        }
    }

    if (!lenguajeSeleccionado) {
        alert("Por favor, seleccione al menos un lenguaje de programación.");
        return false;
    }

    // 4. Validar que se haya seleccionado un archivo (Foto)
    if (foto === "") {
        alert("Por favor, adjunte una foto.");
        return false;
    }

    // Si todo es correcto, permite enviar los datos al EncuestaController
    return true;
}
