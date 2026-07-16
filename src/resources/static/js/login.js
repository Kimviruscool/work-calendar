// 로그인 <-> 회원가입 폼 전환
function toggleForm() {
    var loginBox = document.getElementById('loginBox');
    var joinBox = document.getElementById('joinBox');
    var showJoin = loginBox.style.display !== 'none';
    loginBox.style.display = showJoin ? 'none' : 'block';
    joinBox.style.display = showJoin ? 'block' : 'none';
    console.log('[login.js] 폼 전환 : ' + (showJoin ? 'JOIN' : 'SIGN IN'));
}

// 회원가입 관련 에러로 다시 돌아온 경우 JOIN 폼을 바로 보여준다
if (typeof showJoinOnLoad !== 'undefined' && showJoinOnLoad) {
    toggleForm();
}
