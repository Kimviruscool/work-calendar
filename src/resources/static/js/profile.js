// 프로필 사진 선택 시 서버에 올리기 전에 미리보기를 바로 보여준다
document.getElementById('profileImage').addEventListener('change', function (e) {
    var file = e.target.files[0];
    if (!file) {
        return;
    }

    console.log('[profile.js] 프로필 사진 선택 : ' + file.name + ' (' + file.size + ' bytes)');

    var reader = new FileReader();
    reader.onload = function (event) {
        var preview = document.getElementById('avatarPreview');
        var fallback = document.getElementById('avatarPreviewFallback');

        if (!preview) {
            // 기존에 사진이 없던 경우 : fallback 글자를 img 로 교체
            preview = document.createElement('img');
            preview.id = 'avatarPreview';
            preview.className = 'avatar-preview';
            fallback.replaceWith(preview);
        }
        preview.src = event.target.result;
        console.log('[profile.js] 미리보기 갱신 완료');
    };
    reader.readAsDataURL(file);
});
