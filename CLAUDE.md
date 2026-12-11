# MyCalendar 项目规则

## 打包与签名（必须遵守）

本项目在多台电脑上打包（家里电脑、公司电脑）。所有 APK 必须用同一把钥匙签名，否则手机无法覆盖安装，只能卸载重装，纪念日等数据会丢失。

- 唯一签名钥匙：`signing/mycalendar.jks`，已提交到 git，密码 `android`，别名 `androiddebugkey`。
- 证书 SHA-256：`0dada15ee822f228072f14fd0eaa8116229cd4f3659ce5adf3116ad360b80332`。
- 打包只用项目根目录的 `build.ps1`，它会自动用上面的钥匙签名，输出 `build/MyCalendar.apk`。
- 打包前先 `git pull`，确认 `signing/mycalendar.jks` 存在。缺失时先同步，不要自己补一把。
- 禁止：生成新钥匙；改用 `build/debug.jks` 或其他钥匙（公司电脑旧的 `build/debug.jks` 已废弃）；替换或删除 `signing/mycalendar.jks`；修改 `build.ps1` 的签名逻辑来绕过以上规则。
- 打包后核对签名：`apksigner verify --print-certs build/MyCalendar.apk` 输出的证书 SHA-256 必须等于上面的值。不一致时不要交付或提交该 APK，先找出原因。
- 如确需更换钥匙，先停下来问用户，并说明更换后手机必须卸载重装、数据会丢失。
