function follow(user) {
    $.ajax({
        type: 'POST',
        url: 'JWT/jku/follow/' + user
    }).then(function (result) {
        $("#toast").append(result);
    })
}
