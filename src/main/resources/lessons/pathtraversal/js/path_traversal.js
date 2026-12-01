/**
 * Show the chosen picture. It stays after the upload, because the server only returns pictures
 * with the extension jpg or png, and the full name often has no extension.
 */
function showChosenPicture(inputId, previewId) {
    const input = document.getElementById(inputId);
    const preview = document.getElementById(previewId);
    const defaultPicture = preview.src;
    let chosenPicture;

    function show(picture) {
        if (chosenPicture) {
            URL.revokeObjectURL(chosenPicture);
        }
        chosenPicture = picture;
        preview.src = picture ?? defaultPicture;
    }

    input.addEventListener("change", function () {
        const file = input.files[0];
        show(file?.type.startsWith("image/") ? URL.createObjectURL(file) : undefined);
    });
    preview.addEventListener("error", function () {
        if (chosenPicture) {
            show(undefined);
        }
    });
}

$(function () {
    showChosenPicture("uploadedFile", "preview");
    showChosenPicture("uploadedFileFix", "previewFix");
    showChosenPicture("uploadedFileRemoveUserInput", "previewRemoveUserInput");
});

webgoat.customjs.profileUpload = function () {

    var picture = document.getElementById("uploadedFile").files[0];
    var formData = new FormData();
    formData.append("uploadedFile", picture);
    formData.append("fullName", $("#fullName").val());
    formData.append("email", $("#email").val());
    formData.append("password", $("#password").val());
    return formData;
}

webgoat.customjs.profileUploadFix = function () {
    var picture = document.getElementById("uploadedFileFix").files[0];
    var formData = new FormData();
    formData.append("uploadedFileFix", picture);
    formData.append("fullNameFix", $("#fullNameFix").val());
    formData.append("emailFix", $("#emailFix").val());
    formData.append("passwordFix", $("#passwordFix").val());
    return formData;
}

webgoat.customjs.profileUploadRemoveUserInput = function () {
    var picture = document.getElementById("uploadedFileRemoveUserInput").files[0];
    var formData = new FormData();
    formData.append("uploadedFileRemoveUserInput", picture);
    formData.append("fullName", $("#fullNameRemoveUserInput").val());
    formData.append("email", $("#emailRemoveUserInput").val());
    formData.append("password", $("#passwordRemoveUserInput").val());
    return formData;
}

function newRandomPicture() {
    $.get("PathTraversal/random-picture", function (result, status) {
        document.getElementById("randomCatPicture").src = "data:image/png;base64," + result;
    });
}

webgoat.customjs.profileZipSlip = function () {
    var picture = document.getElementById("uploadedFileZipSlip").files[0];
    var formData = new FormData();
    formData.append("uploadedFileZipSlip", picture);
    formData.append("fullName", $("#fullNameZipSlip").val());
    formData.append("email", $("#emailZipSlip").val());
    formData.append("password", $("#passwordZipSlip").val());
    return formData;
}
