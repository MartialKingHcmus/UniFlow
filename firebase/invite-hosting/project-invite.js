const code = location.hash.slice(1);
if (/^[a-f0-9]{16}$/i.test(code)) {
  const link = document.getElementById("open");
  link.href = `uniflow://project-invite#${code.toUpperCase()}`;
  link.hidden = false;
} else {
  document.getElementById("hint").textContent = "Link mời không hợp lệ. Hãy yêu cầu nhóm gửi lại lời mời.";
}
