param(
    [string]$Username = 'admin',
    [string]$Password = '123456',
    [string]$BaseUrl = 'http://localhost:8080'
)

$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

function Show-Title($text) {
    Write-Host ''
    Write-Host "===== $text =====" -ForegroundColor Cyan
}

# 统一请求封装：手动按 UTF-8 解码响应，兼容 Windows PowerShell 5.1
function Invoke-Api {
    param(
        [string]$Method = 'Get',
        [string]$Path,
        $Body = $null,
        $Headers = @{}
    )
    $params = @{ Method = $Method; Uri = "$BaseUrl$Path"; Headers = $Headers; UseBasicParsing = $true }
    if ($null -ne $Body) {
        $json = $Body | ConvertTo-Json -Compress
        $params['ContentType'] = 'application/json; charset=utf-8'
        $params['Body'] = [System.Text.Encoding]::UTF8.GetBytes($json)
    }
    $resp = Invoke-WebRequest @params
    if ($resp.RawContentStream) {
        $text = [System.Text.Encoding]::UTF8.GetString($resp.RawContentStream.ToArray())
    } else {
        $text = $resp.Content
    }
    return ($text | ConvertFrom-Json)
}

# 1. 登录：向后端换取 token
try {
    $login = Invoke-Api -Method 'Post' -Path '/api/auth/login' -Body @{ username = $Username; password = $Password }
} catch {
    Write-Host "无法连接后端 $BaseUrl ，请确认后端服务已启动（8080 端口）。" -ForegroundColor Red
    Write-Host $_.Exception.Message -ForegroundColor DarkGray
    exit 1
}

if ($login.code -ne 200) {
    Write-Host "登录失败：$($login.message)" -ForegroundColor Red
    exit 1
}

$token = $login.data.token
$user = $login.data.user

Write-Host '登录成功！' -ForegroundColor Green
Write-Host "当前账号：$($user.realName)（$($user.username)）  角色：$($user.role)"
if ($user.className) {
    Write-Host "学院 / 专业 / 班级：$($user.collegeName) / $($user.majorName) / $($user.className)"
} elseif ($user.collegeName) {
    Write-Host "所属学院：$($user.collegeName)  职称：$($user.title)"
}
$preview = $token.Substring(0, [Math]::Min(30, $token.Length))
Write-Host "Token（前 30 位）：$preview..."
Write-Host '说明：登录 = 后端发一张 2 小时有效的通行证(token)，后面的请求都要在请求头带上它。' -ForegroundColor DarkGray

$headers = @{ Authorization = "Bearer $token" }

# 2. 带上 token 查当前登录用户
Show-Title '1. 用 token 查当前登录用户（GET /api/auth/me）'
$me = Invoke-Api -Path '/api/auth/me' -Headers $headers
Write-Host "接口返回 code=$($me.code)，用户名=$($me.data.username)，姓名=$($me.data.realName)，角色=$($me.data.role)"

if ($user.role -eq 'ADMIN') {
    # 3. 管理员工作台统计
    Show-Title '2. 管理员工作台统计（GET /api/admin/dashboard/stats）'
    $stats = Invoke-Api -Path '/api/admin/dashboard/stats' -Headers $headers
    $d = $stats.data
    Write-Host "学院 $($d.collegeCount) 个 | 专业 $($d.majorCount) 个 | 行政班 $($d.classCount) 个 | 教师 $($d.teacherCount) 人 | 学生 $($d.studentCount) 人 | 课程 $($d.courseCount) 门 | 教学班 $($d.teachingClassCount) 个"

    # 4. 教学班列表
    Show-Title '3. 教学班列表（GET /api/admin/teaching-classes）'
    $tc = Invoke-Api -Path '/api/admin/teaching-classes?page=1&size=10' -Headers $headers
    foreach ($row in $tc.data.list) {
        Write-Host ("{0} | 教师：{1} | 选课 {2}/{3} 人 | 作业 {4} 次" -f $row.teachingClassName, $row.teacherName, $row.selectedCount, $row.capacity, $row.homeworkCount)
    }

    # 5. 学生名单
    Show-Title '4. 学生名单（前 8 条，GET /api/admin/users?role=STUDENT）'
    $stu = Invoke-Api -Path '/api/admin/users?role=STUDENT&page=1&size=8' -Headers $headers
    foreach ($row in $stu.data.list) {
        Write-Host ("{0}  {1}  {2}  {3}" -f $row.username, $row.realName, $row.className, $row.majorName)
    }

    Write-Host ''
    Write-Host '想看其它账号：try-login.cmd JXUST001 123456   或   try-login.cmd 11408001 123456' -ForegroundColor Yellow
} else {
    Write-Host ''
    Write-Host '登录与“查当前用户”已正常。教师端 / 学生端业务接口在下一步实现，目前该角色只能验证登录。' -ForegroundColor Yellow
}