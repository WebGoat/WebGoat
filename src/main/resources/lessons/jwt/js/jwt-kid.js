function startFollowing(user) {
    $.ajax({
        type: 'POST',
        url: 'JWT/kid/follow/' + user
    }).then(function (result) {
        $("#toast-kid").append(result);
    })
}
