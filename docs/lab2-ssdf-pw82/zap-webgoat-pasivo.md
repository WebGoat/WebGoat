# ZAP Scanning Report

ZAP by [Checkmarx](https://checkmarx.com/).


## Summary of Alerts

| Risk Level | Number of Alerts |
| --- | --- |
| High | 0 |
| Medium | 4 |
| Low | 4 |
| Informational | 4 |




## Insights

| Level | Reason | Site | Description | Statistic |
| --- | --- | --- | --- | --- |
| Info | Informational | http://localhost:8080 | Percentage of responses with status code 2xx | 93 % |
| Info | Informational | http://localhost:8080 | Percentage of responses with status code 3xx | 4 % |
| Info | Informational | http://localhost:8080 | Percentage of responses with status code 4xx | 2 % |
| Info | Informational | http://localhost:8080 | Percentage of endpoints with content type application/json | 62 % |
| Info | Informational | http://localhost:8080 | Percentage of endpoints with content type application/vnd.spring-boot.actuator.v3+json | 1 % |
| Info | Informational | http://localhost:8080 | Percentage of endpoints with content type text/css | 1 % |
| Info | Informational | http://localhost:8080 | Percentage of endpoints with content type text/html | 31 % |
| Info | Informational | http://localhost:8080 | Percentage of endpoints with content type text/javascript | 1 % |
| Info | Informational | http://localhost:8080 | Percentage of endpoints with content type text/plain | 1 % |
| Info | Informational | http://localhost:8080 | Percentage of endpoints with method GET | 98 % |
| Info | Informational | http://localhost:8080 | Percentage of endpoints with method POST | 1 % |
| Info | Informational | http://localhost:8080 | Count of total endpoints | 159    |
| Info | Informational | http://localhost:8080 | Percentage of slow responses | 17 % |
| Info | Informational | http://localhost:9090 | Percentage of responses with status code 2xx | 50 % |
| Info | Informational | http://localhost:9090 | Percentage of responses with status code 3xx | 50 % |
| Info | Informational | http://localhost:9090 | Percentage of endpoints with content type text/html | 50 % |
| Info | Informational | http://localhost:9090 | Percentage of endpoints with method GET | 100 % |
| Info | Informational | http://localhost:9090 | Count of total endpoints | 2    |







## Alerts

| Name | Risk Level | Number of Instances |
| --- | --- | --- |
| Absence of Anti-CSRF Tokens | Medium | Systemic |
| Content Security Policy (CSP) Header Not Set | Medium | Systemic |
| Missing Anti-clickjacking Header | Medium | Systemic |
| Sub Resource Integrity Attribute Missing | Medium | 3 |
| Cookie without SameSite Attribute | Low | 4 |
| Private IP Disclosure | Low | 2 |
| Timestamp Disclosure - Unix | Low | 2 |
| X-Content-Type-Options Header Missing | Low | Systemic |
| Authentication Request Identified | Informational | 1 |
| Information Disclosure - Suspicious Comments | Informational | 11 |
| Modern Web Application | Informational | Systemic |
| Session Management Response Identified | Informational | 6 |




## Alert Detail



### [ Absence of Anti-CSRF Tokens ](https://www.zaproxy.org/docs/alerts/10202/)



##### Medium (Low)

### Description

No Anti-CSRF tokens were found in a HTML submission form.
A cross-site request forgery is an attack that involves forcing a victim to send an HTTP request to a target destination without their knowledge or intent in order to perform an action as the victim. The underlying cause is application functionality using predictable URL/form actions in a repeatable way. The nature of the attack is that CSRF exploits the trust that a web site has for a user. By contrast, cross-site scripting (XSS) exploits the trust that a user has for a web site. Like XSS, CSRF attacks are not necessarily cross-site, but they can be. Cross-site request forgery is also known as CSRF, XSRF, one-click attack, session riding, confused deputy, and sea surf.

CSRF attacks are effective in a number of situations, including:
    * The victim has an active session on the target site.
    * The victim is authenticated via HTTP auth on the target site.
    * The victim is on the same local network as the target site.

CSRF has primarily been used to perform an action against a target site using the victim's privileges, but recent techniques have been discovered to disclose information by gaining access to the response. The risk of information disclosure is dramatically increased when the target site is vulnerable to XSS, because XSS can be used as a platform for CSRF, allowing the attack to operate within the bounds of the same-origin policy.

* URL: http://localhost:8080/WebGoat/WebGoatIntroduction.lesson
  * Node Name: `http://localhost:8080/WebGoat/WebGoatIntroduction.lesson`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `<form class="attack-form" accept-charset="UNKNOWN"  style="position:relative;top:-50px"
              method="POST" name="secondform"
              action="/WebGoat/WebGoat/mail/send">`
  * Other Info: `No known Anti-CSRF token [anticsrf, CSRFToken, __RequestVerificationToken, csrfmiddlewaretoken, authenticity_token, OWASP_CSRFTOKEN, anoncsrf, csrf_token, _csrf, _csrfSecret, __csrf_magic, CSRF, _token, _csrf_token, _csrfToken] was found in the following HTML form: [Form 2: "email" ].`
* URL: http://localhost:8080/WebGoat/WebGoatIntroduction.lesson
  * Node Name: `http://localhost:8080/WebGoat/WebGoatIntroduction.lesson`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `<form class="attack-form" accept-charset="UNKNOWN"  style="position:relative;top:150px"
              method="POST" name="form"
              action="/WebGoat/WebGoat/mail">`
  * Other Info: `No known Anti-CSRF token [anticsrf, CSRFToken, __RequestVerificationToken, csrfmiddlewaretoken, authenticity_token, OWASP_CSRFTOKEN, anoncsrf, csrf_token, _csrf, _csrfSecret, __csrf_magic, CSRF, _token, _csrf_token, _csrfToken] was found in the following HTML form: [Form 1: "uniqueCode" ].`
* URL: http://localhost:8080/WebGoat/WebWolfIntroduction.lesson
  * Node Name: `http://localhost:8080/WebGoat/WebWolfIntroduction.lesson`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `<form class="attack-form" accept-charset="UNKNOWN"
              method="POST" name="form"
              action="/WebGoat/WebWolf/landing">`
  * Other Info: `No known Anti-CSRF token [anticsrf, CSRFToken, __RequestVerificationToken, csrfmiddlewaretoken, authenticity_token, OWASP_CSRFTOKEN, anoncsrf, csrf_token, _csrf, _csrfSecret, __csrf_magic, CSRF, _token, _csrf_token, _csrfToken] was found in the following HTML form: [Form 1: "uniqueCode" ].`
* URL: http://localhost:8080/WebGoat/login
  * Node Name: `http://localhost:8080/WebGoat/login`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `<form action="/WebGoat/login" method='POST' style="width: 200px;">`
  * Other Info: `No known Anti-CSRF token [anticsrf, CSRFToken, __RequestVerificationToken, csrfmiddlewaretoken, authenticity_token, OWASP_CSRFTOKEN, anoncsrf, csrf_token, _csrf, _csrfSecret, __csrf_magic, CSRF, _token, _csrf_token, _csrfToken] was found in the following HTML form: [Form 1: "exampleInputEmail1" "exampleInputPassword1" ].`
* URL: http://localhost:8080/WebGoat/registration
  * Node Name: `http://localhost:8080/WebGoat/registration`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `<form class="form-horizontal" action="/WebGoat/register.mvc" method='POST'>`
  * Other Info: `No known Anti-CSRF token [anticsrf, CSRFToken, __RequestVerificationToken, csrfmiddlewaretoken, authenticity_token, OWASP_CSRFTOKEN, anoncsrf, csrf_token, _csrf, _csrfSecret, __csrf_magic, CSRF, _token, _csrf_token, _csrfToken] was found in the following HTML form: [Form 1: "agree" "matchingPassword" "password" "username" ].`
* URL: http://localhost:9090/WebWolf/login
  * Node Name: `http://localhost:9090/WebWolf/login`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `<form action="/WebWolf/login" method="post">`
  * Other Info: `No known Anti-CSRF token [anticsrf, CSRFToken, __RequestVerificationToken, csrfmiddlewaretoken, authenticity_token, OWASP_CSRFTOKEN, anoncsrf, csrf_token, _csrf, _csrfSecret, __csrf_magic, CSRF, _token, _csrf_token, _csrfToken] was found in the following HTML form: [Form 1: "password" "username" ].`

Instances: Systemic


### Solution

Phase: Architecture and Design
Use a vetted library or framework that does not allow this weakness to occur or provides constructs that make this weakness easier to avoid.
For example, use anti-CSRF packages such as the OWASP CSRFGuard.

Phase: Implementation
Ensure that your application is free of cross-site scripting issues, because most CSRF defenses can be bypassed using attacker-controlled script.

Phase: Architecture and Design
Generate a unique nonce for each form, place the nonce into the form, and verify the nonce upon receipt of the form. Be sure that the nonce is not predictable (CWE-330).
Note that this can be bypassed using XSS.

Identify especially dangerous operations. When the user performs a dangerous operation, send a separate confirmation request to ensure that the user intended to perform that operation.
Note that this can be bypassed using XSS.

Use the ESAPI Session Management control.
This control includes a component for CSRF.

Do not use the GET method for any request that triggers a state change.

Phase: Implementation
Check the HTTP Referer header to see if the request originated from an expected page. This could break legitimate functionality, because users or proxies may have disabled sending the Referer for privacy reasons.

### Reference


* [ https://cheatsheetseries.owasp.org/cheatsheets/Cross-Site_Request_Forgery_Prevention_Cheat_Sheet.html ](https://cheatsheetseries.owasp.org/cheatsheets/Cross-Site_Request_Forgery_Prevention_Cheat_Sheet.html)
* [ https://cwe.mitre.org/data/definitions/352.html ](https://cwe.mitre.org/data/definitions/352.html)


#### CWE Id: [ 352 ](https://cwe.mitre.org/data/definitions/352.html)


#### WASC Id: 9

#### Source ID: 3

### [ Content Security Policy (CSP) Header Not Set ](https://www.zaproxy.org/docs/alerts/10038/)



##### Medium (High)

### Description

Content Security Policy (CSP) is an added layer of security that helps to detect and mitigate certain types of attacks, including Cross Site Scripting (XSS) and data injection attacks. These attacks are used for everything from data theft to site defacement or distribution of malware. CSP provides a set of standard HTTP headers that allow website owners to declare approved sources of content that browsers should be allowed to load on that page — covered types are JavaScript, CSS, HTML frames, fonts, images and embeddable objects such as Java applets, ActiveX, audio and video files.

* URL: http://localhost:8080/WebGoat/WebGoatIntroduction.lesson
  * Node Name: `http://localhost:8080/WebGoat/WebGoatIntroduction.lesson`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: ``
* URL: http://localhost:8080/WebGoat/login
  * Node Name: `http://localhost:8080/WebGoat/login`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: ``
* URL: http://localhost:8080/WebGoat/mail
  * Node Name: `http://localhost:8080/WebGoat/mail`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: ``
* URL: http://localhost:8080/WebGoat/registration
  * Node Name: `http://localhost:8080/WebGoat/registration`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: ``
* URL: http://localhost:8080/WebGoat/start.mvc
  * Node Name: `http://localhost:8080/WebGoat/start.mvc`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: ``
* URL: http://localhost:9090/WebWolf/login
  * Node Name: `http://localhost:9090/WebWolf/login`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: ``

Instances: Systemic


### Solution

Ensure that your web server, application server, load balancer, etc. is configured to set the Content-Security-Policy header.

### Reference


* [ https://developer.mozilla.org/en-US/docs/Web/HTTP/Guides/CSP ](https://developer.mozilla.org/en-US/docs/Web/HTTP/Guides/CSP)
* [ https://cheatsheetseries.owasp.org/cheatsheets/Content_Security_Policy_Cheat_Sheet.html ](https://cheatsheetseries.owasp.org/cheatsheets/Content_Security_Policy_Cheat_Sheet.html)
* [ https://www.w3.org/TR/CSP/ ](https://www.w3.org/TR/CSP/)
* [ https://w3c.github.io/webappsec-csp/ ](https://w3c.github.io/webappsec-csp/)
* [ https://web.dev/articles/csp ](https://web.dev/articles/csp)
* [ https://caniuse.com/#feat=contentsecuritypolicy ](https://caniuse.com/#feat=contentsecuritypolicy)
* [ https://content-security-policy.com/ ](https://content-security-policy.com/)


#### CWE Id: [ 693 ](https://cwe.mitre.org/data/definitions/693.html)


#### WASC Id: 15

#### Source ID: 3

### [ Missing Anti-clickjacking Header ](https://www.zaproxy.org/docs/alerts/10020/)



##### Medium (Medium)

### Description

The response does not protect against 'ClickJacking' attacks. It should include either Content-Security-Policy with 'frame-ancestors' directive or X-Frame-Options.

* URL: http://localhost:8080/WebGoat/WebGoatIntroduction.lesson
  * Node Name: `http://localhost:8080/WebGoat/WebGoatIntroduction.lesson`
  * Method: `GET`
  * Parameter: `x-frame-options`
  * Attack: ``
  * Evidence: ``
  * Other Info: ``
* URL: http://localhost:8080/WebGoat/login
  * Node Name: `http://localhost:8080/WebGoat/login`
  * Method: `GET`
  * Parameter: `x-frame-options`
  * Attack: ``
  * Evidence: ``
  * Other Info: ``
* URL: http://localhost:8080/WebGoat/mail
  * Node Name: `http://localhost:8080/WebGoat/mail`
  * Method: `GET`
  * Parameter: `x-frame-options`
  * Attack: ``
  * Evidence: ``
  * Other Info: ``
* URL: http://localhost:8080/WebGoat/registration
  * Node Name: `http://localhost:8080/WebGoat/registration`
  * Method: `GET`
  * Parameter: `x-frame-options`
  * Attack: ``
  * Evidence: ``
  * Other Info: ``
* URL: http://localhost:8080/WebGoat/start.mvc
  * Node Name: `http://localhost:8080/WebGoat/start.mvc`
  * Method: `GET`
  * Parameter: `x-frame-options`
  * Attack: ``
  * Evidence: ``
  * Other Info: ``

Instances: Systemic


### Solution

Modern Web browsers support the Content-Security-Policy and X-Frame-Options HTTP headers. Ensure one of them is set on all web pages returned by your site/app.
If you expect the page to be framed only by pages on your server (e.g. it's part of a FRAMESET) then you'll want to use SAMEORIGIN, otherwise if you never expect the page to be framed, you should use DENY. Alternatively consider implementing Content Security Policy's "frame-ancestors" directive.

### Reference


* [ https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Headers/X-Frame-Options ](https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Headers/X-Frame-Options)


#### CWE Id: [ 1021 ](https://cwe.mitre.org/data/definitions/1021.html)


#### WASC Id: 15

#### Source ID: 3

### [ Sub Resource Integrity Attribute Missing ](https://www.zaproxy.org/docs/alerts/90003/)



##### Medium (High)

### Description

The integrity attribute is missing on a script or link tag served by an external server. The integrity tag prevents an attacker who have gained access to this server from injecting a malicious content.

* URL: http://localhost:8080/WebGoat/HijackSession.lesson
  * Node Name: `http://localhost:8080/WebGoat/HijackSession.lesson`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `<link rel="stylesheet" type="text/css"
	href="http://code.jquery.com/ui/1.9.1/themes/base/jquery-ui.css" />`
  * Other Info: ``
* URL: http://localhost:8080/WebGoat/SpoofCookie.lesson
  * Node Name: `http://localhost:8080/WebGoat/SpoofCookie.lesson`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `<link rel="stylesheet" type="text/css"
	href="http://code.jquery.com/ui/1.9.1/themes/base/jquery-ui.css" />`
  * Other Info: ``
* URL: http://localhost:8080/WebGoat/VulnerableComponents.lesson
  * Node Name: `http://localhost:8080/WebGoat/VulnerableComponents.lesson`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `<link rel="stylesheet" type="text/css" href="http://code.jquery.com/ui/1.9.1/themes/base/jquery-ui.css" />`
  * Other Info: ``


Instances: 3

### Solution

Provide a valid integrity attribute to the tag.

### Reference


* [ https://developer.mozilla.org/en-US/docs/Web/Security/Defenses/Subresource_Integrity ](https://developer.mozilla.org/en-US/docs/Web/Security/Defenses/Subresource_Integrity)


#### CWE Id: [ 345 ](https://cwe.mitre.org/data/definitions/345.html)


#### WASC Id: 15

#### Source ID: 3

### [ Cookie without SameSite Attribute ](https://www.zaproxy.org/docs/alerts/10054/)



##### Low (Medium)

### Description

A cookie has been set without the SameSite attribute, which means that the cookie can be sent as a result of a 'cross-site' request. The SameSite attribute is an effective counter measure to cross-site request forgery, cross-site script inclusion, and timing attacks.

* URL: http://localhost:8080/WebGoat/
  * Node Name: `http://localhost:8080/WebGoat/`
  * Method: `GET`
  * Parameter: `JSESSIONID`
  * Attack: ``
  * Evidence: `Set-Cookie: JSESSIONID`
  * Other Info: ``
* URL: http://localhost:9090/WebWolf/
  * Node Name: `http://localhost:9090/WebWolf/`
  * Method: `GET`
  * Parameter: `WEBWOLFSESSION`
  * Attack: ``
  * Evidence: `Set-Cookie: WEBWOLFSESSION`
  * Other Info: ``
* URL: http://localhost:8080/WebGoat/login
  * Node Name: `http://localhost:8080/WebGoat/login ()(password,username)`
  * Method: `POST`
  * Parameter: `JSESSIONID`
  * Attack: ``
  * Evidence: `Set-Cookie: JSESSIONID`
  * Other Info: ``
* URL: http://localhost:8080/WebGoat/register.mvc
  * Node Name: `http://localhost:8080/WebGoat/register.mvc ()(agree,matchingPassword,password,username)`
  * Method: `POST`
  * Parameter: `JSESSIONID`
  * Attack: ``
  * Evidence: `Set-Cookie: JSESSIONID`
  * Other Info: ``


Instances: 4

### Solution

Ensure that the SameSite attribute is set to either 'lax' or ideally 'strict' for all cookies.

### Reference


* [ https://datatracker.ietf.org/doc/html/draft-ietf-httpbis-cookie-same-site ](https://datatracker.ietf.org/doc/html/draft-ietf-httpbis-cookie-same-site)


#### CWE Id: [ 1275 ](https://cwe.mitre.org/data/definitions/1275.html)


#### WASC Id: 13

#### Source ID: 3

### [ Private IP Disclosure ](https://www.zaproxy.org/docs/alerts/2/)



##### Low (Medium)

### Description

A private IP (such as 10.x.x.x, 172.x.x.x, 192.168.x.x) or an Amazon EC2 private hostname (for example, ip-10-0-56-78) has been found in the HTTP response body. This information might be helpful for further attacks targeting internal systems.

* URL: http://localhost:8080/WebGoat/CommandInjection.lesson
  * Node Name: `http://localhost:8080/WebGoat/CommandInjection.lesson`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `192.168.0.10`
  * Other Info: `192.168.0.10
192.168.0.10
`
* URL: http://localhost:8080/WebGoat/LessonTemplate.lesson
  * Node Name: `http://localhost:8080/WebGoat/LessonTemplate.lesson`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `192.168.4.0`
  * Other Info: `192.168.4.0
192.168.2.1
192.168.3.3
192.168.6.4
`


Instances: 2

### Solution

Remove the private IP address from the HTTP response body. For comments, use JSP/ASP/PHP comment instead of HTML/JavaScript comment which can be seen by client browsers.

### Reference


* [ https://datatracker.ietf.org/doc/html/rfc1918 ](https://datatracker.ietf.org/doc/html/rfc1918)


#### CWE Id: [ 497 ](https://cwe.mitre.org/data/definitions/497.html)


#### WASC Id: 13

#### Source ID: 3

### [ Timestamp Disclosure - Unix ](https://www.zaproxy.org/docs/alerts/10096/)



##### Low (Low)

### Description

A timestamp was disclosed by the application/web server. - Unix

* URL: http://localhost:8080/WebGoat/JWT.lesson
  * Node Name: `http://localhost:8080/WebGoat/JWT.lesson`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `1516239022`
  * Other Info: `1516239022, which evaluates to: 2018-01-18 01:30:22.`
* URL: http://localhost:8080/WebGoat/JWT.lesson
  * Node Name: `http://localhost:8080/WebGoat/JWT.lesson`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `1608128566`
  * Other Info: `1608128566, which evaluates to: 2020-12-16 14:22:46.`


Instances: 2

### Solution

Manually confirm that the timestamp data is not sensitive, and that the data cannot be aggregated to disclose exploitable patterns.

### Reference


* [ https://cwe.mitre.org/data/definitions/200.html ](https://cwe.mitre.org/data/definitions/200.html)


#### CWE Id: [ 497 ](https://cwe.mitre.org/data/definitions/497.html)


#### WASC Id: 13

#### Source ID: 3

### [ X-Content-Type-Options Header Missing ](https://www.zaproxy.org/docs/alerts/10021/)



##### Low (Medium)

### Description

The Anti-MIME-Sniffing header X-Content-Type-Options was not set to 'nosniff'. This allows older versions of Internet Explorer and Chrome to perform MIME-sniffing on the response body, potentially causing the response body to be interpreted and displayed as a content type other than the declared content type. Current (early 2014) and legacy versions of Firefox will use the declared content type (if one is set), rather than performing MIME-sniffing.

* URL: http://localhost:8080/WebGoat/login
  * Node Name: `http://localhost:8080/WebGoat/login`
  * Method: `GET`
  * Parameter: `x-content-type-options`
  * Attack: ``
  * Evidence: ``
  * Other Info: `This issue still applies to error type pages (401, 403, 500, etc.) as those pages are often still affected by injection issues, in which case there is still concern for browsers sniffing pages away from their actual content type.
At "High" threshold this scan rule will not alert on client or server error responses.`
* URL: http://localhost:8080/WebGoat/registration
  * Node Name: `http://localhost:8080/WebGoat/registration`
  * Method: `GET`
  * Parameter: `x-content-type-options`
  * Attack: ``
  * Evidence: ``
  * Other Info: `This issue still applies to error type pages (401, 403, 500, etc.) as those pages are often still affected by injection issues, in which case there is still concern for browsers sniffing pages away from their actual content type.
At "High" threshold this scan rule will not alert on client or server error responses.`
* URL: http://localhost:8080/WebGoat/service/lessonmenu.mvc
  * Node Name: `http://localhost:8080/WebGoat/service/lessonmenu.mvc`
  * Method: `GET`
  * Parameter: `x-content-type-options`
  * Attack: ``
  * Evidence: ``
  * Other Info: `This issue still applies to error type pages (401, 403, 500, etc.) as those pages are often still affected by injection issues, in which case there is still concern for browsers sniffing pages away from their actual content type.
At "High" threshold this scan rule will not alert on client or server error responses.`
* URL: http://localhost:8080/WebGoat/service/reportcard.mvc
  * Node Name: `http://localhost:8080/WebGoat/service/reportcard.mvc`
  * Method: `GET`
  * Parameter: `x-content-type-options`
  * Attack: ``
  * Evidence: ``
  * Other Info: `This issue still applies to error type pages (401, 403, 500, etc.) as those pages are often still affected by injection issues, in which case there is still concern for browsers sniffing pages away from their actual content type.
At "High" threshold this scan rule will not alert on client or server error responses.`
* URL: http://localhost:8080/WebGoat/start.mvc
  * Node Name: `http://localhost:8080/WebGoat/start.mvc`
  * Method: `GET`
  * Parameter: `x-content-type-options`
  * Attack: ``
  * Evidence: ``
  * Other Info: `This issue still applies to error type pages (401, 403, 500, etc.) as those pages are often still affected by injection issues, in which case there is still concern for browsers sniffing pages away from their actual content type.
At "High" threshold this scan rule will not alert on client or server error responses.`

Instances: Systemic


### Solution

Ensure that the application/web server sets the Content-Type header appropriately, and that it sets the X-Content-Type-Options header to 'nosniff' for all web pages.
If possible, ensure that the end user uses a standards-compliant and modern web browser that does not perform MIME-sniffing at all, or that can be directed by the web application/web server to not perform MIME-sniffing.

### Reference


* [ https://learn.microsoft.com/en-us/previous-versions/windows/internet-explorer/ie-developer/compatibility/gg622941(v=vs.85) ](https://learn.microsoft.com/en-us/previous-versions/windows/internet-explorer/ie-developer/compatibility/gg622941(v=vs.85))
* [ https://community.owasp.org/Security_Headers ](https://community.owasp.org/Security_Headers)


#### CWE Id: [ 693 ](https://cwe.mitre.org/data/definitions/693.html)


#### WASC Id: 15

#### Source ID: 3

### [ Authentication Request Identified ](https://www.zaproxy.org/docs/alerts/10111/)



##### Informational (High)

### Description

The given request has been identified as an authentication request. The 'Other Info' field contains a set of key=value lines which identify any relevant fields. If the request is in a context which has an Authentication Method set to "Auto-Detect" then this rule will change the authentication to match the request identified.

* URL: http://localhost:8080/WebGoat/login
  * Node Name: `http://localhost:8080/WebGoat/login ()(password,username)`
  * Method: `POST`
  * Parameter: `username`
  * Attack: ``
  * Evidence: `password`
  * Other Info: `userParam=username
userValue=zaplab2
passwordParam=password`


Instances: 1

### Solution

This is an informational alert rather than a vulnerability and so there is nothing to fix.

### Reference


* [ https://www.zaproxy.org/docs/desktop/addons/authentication-helper/auth-req-id/ ](https://www.zaproxy.org/docs/desktop/addons/authentication-helper/auth-req-id/)



#### Source ID: 3

### [ Information Disclosure - Suspicious Comments ](https://www.zaproxy.org/docs/alerts/10027/)



##### Informational (Medium)

### Description

The response appears to contain suspicious comments which may help an attacker.

* URL: http://localhost:8080/WebGoat/ClientSideFiltering.lesson
  * Node Name: `http://localhost:8080/WebGoat/ClientSideFiltering.lesson`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `wing div's, this is where your feedback/outpu`
  * Other Info: `The following pattern was used: \bWHERE\b and was detected in likely comment: "<!-- do not remove the two following div's, this is where your feedback/output will land -->", see evidence field for the suspicious comment/snippet.`
* URL: http://localhost:8080/WebGoat/CrossSiteScriptingStored.lesson
  * Node Name: `http://localhost:8080/WebGoat/CrossSiteScriptingStored.lesson`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `<!-- this will be where they can store the `
  * Other Info: `The following pattern was used: \bWHERE\b and was detected in likely comment: "<!-- this will be where they can store the additional comment -->", see evidence field for the suspicious comment/snippet.`
* URL: http://localhost:8080/WebGoat/HttpBasics.lesson
  * Node Name: `http://localhost:8080/WebGoat/HttpBasics.lesson`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `wing div's, this is where your feedback/outpu`
  * Other Info: `The following pattern was used: \bWHERE\b and was detected 2 times, the first in likely comment: "<!-- do not remove the two following div's, this is where your feedback/output will land -->", see evidence field for the suspicious comment/snippet.`
* URL: http://localhost:8080/WebGoat/IDOR.lesson
  * Node Name: `http://localhost:8080/WebGoat/IDOR.lesson`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `wing div's, this is where your feedback/outpu`
  * Other Info: `The following pattern was used: \bWHERE\b and was detected in likely comment: "<!-- do not remove the two following div's, this is where your feedback/output will land -->", see evidence field for the suspicious comment/snippet.`
* URL: http://localhost:8080/WebGoat/LessonTemplate.lesson
  * Node Name: `http://localhost:8080/WebGoat/LessonTemplate.lesson`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `wing div's, this is where your feedback/outpu`
  * Other Info: `The following pattern was used: \bWHERE\b and was detected in likely comment: "<!-- do not remove the two following div's, this is where your feedback/output will land -->", see evidence field for the suspicious comment/snippet.`
* URL: http://localhost:8080/WebGoat/VulnerableComponents.lesson
  * Node Name: `http://localhost:8080/WebGoat/VulnerableComponents.lesson`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `wing div's, this is where your feedback/outpu`
  * Other Info: `The following pattern was used: \bWHERE\b and was detected 3 times, the first in likely comment: "<!-- do not remove the two following div's, this is where your feedback/output will land -->", see evidence field for the suspicious comment/snippet.`
* URL: http://localhost:8080/WebGoat/js/goatApp/view/AdminView.js
  * Node Name: `http://localhost:8080/WebGoat/js/goatApp/view/AdminView.js`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `t from GET /service/admin/users via AdminMode`
  * Other Info: `The following pattern was used: \bADMIN\b and was detected in likely comment: "/*
 * Backbone view for the administration panel.
 * Follows the same pattern as ReportCardView.js.
 *
 * Fetches the user list ", see evidence field for the suspicious comment/snippet.`
* URL: http://localhost:8080/WebGoat/start.mvc
  * Node Name: `http://localhost:8080/WebGoat/start.mvc`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `-- free flag images from https://flagicons.l`
  * Other Info: `The following pattern was used: \bFROM\b and was detected in likely comment: "<!-- free flag images from https://flagicons.lipis.dev -->", see evidence field for the suspicious comment/snippet.`
* URL: http://localhost:8080/WebGoat/start.mvc
  * Node Name: `http://localhost:8080/WebGoat/start.mvc`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `<!-- Admin panel: visible only`
  * Other Info: `The following pattern was used: \bADMIN\b and was detected in likely comment: "<!-- Admin panel: visible only to administrators -->", see evidence field for the suspicious comment/snippet.`
* URL: http://localhost:8080/WebGoat/start.mvc
  * Node Name: `http://localhost:8080/WebGoat/start.mvc`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `<!-- language select menu item -->`
  * Other Info: `The following pattern was used: \bSELECT\b and was detected in likely comment: "<!-- language select menu item -->", see evidence field for the suspicious comment/snippet.`
* URL: http://localhost:8080/WebGoat/start.mvc
  * Node Name: `http://localhost:8080/WebGoat/start.mvc`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `<!-- user menu item -->`
  * Other Info: `The following pattern was used: \bUSER\b and was detected 3 times, the first in likely comment: "<!-- user menu item -->", see evidence field for the suspicious comment/snippet.`


Instances: 11

### Solution

Remove all comments that return information that may help an attacker and fix any underlying problems they refer to.

### Reference



#### CWE Id: [ 615 ](https://cwe.mitre.org/data/definitions/615.html)


#### WASC Id: 13

#### Source ID: 3

### [ Modern Web Application ](https://www.zaproxy.org/docs/alerts/10109/)



##### Informational (Medium)

### Description

The application appears to be a modern web application. If you need to explore it automatically then the Client Spider may well be more effective than the standard one.

* URL: http://localhost:8080/WebGoat/CIA.lesson
  * Node Name: `http://localhost:8080/WebGoat/CIA.lesson`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `<script src="/WebGoat/js/quiz.js" language="JavaScript"></script>`
  * Other Info: `No links have been found while there are scripts, which is an indication that this is a modern web application.`
* URL: http://localhost:8080/WebGoat/ChromeDevTools.lesson
  * Node Name: `http://localhost:8080/WebGoat/ChromeDevTools.lesson`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `<script>
                // sample custom javascript in the recommended way ...
                // a namespace has been assigned for it, but you can roll your own if you prefer
                document.getElementById("btn").addEventListener("click", function() {
                    document.getElementById("networkNum").value = Math.random() * 100;
                    document.getElementById("networkNumCopy").value = document.getElementById("networkNum").value;
                });
            </script>`
  * Other Info: `No links have been found while there are scripts, which is an indication that this is a modern web application.`
* URL: http://localhost:8080/WebGoat/MissingFunctionAC.lesson
  * Node Name: `http://localhost:8080/WebGoat/MissingFunctionAC.lesson`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `<a class="navbar-brand" href="#">WebGoat</a>`
  * Other Info: `Links have been found that do not have traditional href attributes, which is an indication that this is a modern web application.`
* URL: http://localhost:8080/WebGoat/mail
  * Node Name: `http://localhost:8080/WebGoat/mail`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `<a href="#" class="mail-header" onclick="toggleMail(this); return false;">
                            <span class="mail-sender">webgoat</span>
                            <span class="mail-title">Welcome to WebGoat</span>
                            <span class="mail-summary">-Hi zaplab2,

Welcome to WebGoat! This is your pers</span>
                            <span class="mail-time">11:32 AM</span>
                        </a>`
  * Other Info: `Links have been found that do not have traditional href attributes, which is an indication that this is a modern web application.`
* URL: http://localhost:8080/WebGoat/start.mvc
  * Node Name: `http://localhost:8080/WebGoat/start.mvc`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `<a role="menuitem" tabindex="-1" href="#">User: <span>zaplab2</span></a>`
  * Other Info: `Links have been found that do not have traditional href attributes, which is an indication that this is a modern web application.`
* URL: http://localhost:9090/WebWolf/login
  * Node Name: `http://localhost:9090/WebWolf/login`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `<a class="nav-link" href="#">
                        </a>`
  * Other Info: `Links have been found that do not have traditional href attributes, which is an indication that this is a modern web application.`

Instances: Systemic


### Solution

This is an informational alert and so no changes are required.

### Reference




#### Source ID: 3

### [ Session Management Response Identified ](https://www.zaproxy.org/docs/alerts/10112/)



##### Informational (High)

### Description

The given response has been identified as containing a session management token. The 'Other Info' field contains a set of header tokens that can be used in the Header Based Session Management Method. If the request is in a context which has a Session Management Method set to "Auto-Detect" then this rule will change the session management to use the tokens identified.

* URL: http://localhost:8080/WebGoat/
  * Node Name: `http://localhost:8080/WebGoat/`
  * Method: `GET`
  * Parameter: `JSESSIONID`
  * Attack: ``
  * Evidence: `JSESSIONID`
  * Other Info: `cookie:JSESSIONID`
* URL: http://localhost:9090/WebWolf/
  * Node Name: `http://localhost:9090/WebWolf/`
  * Method: `GET`
  * Parameter: `WEBWOLFSESSION`
  * Attack: ``
  * Evidence: `WEBWOLFSESSION`
  * Other Info: `cookie:WEBWOLFSESSION`
* URL: http://localhost:8080/WebGoat/login
  * Node Name: `http://localhost:8080/WebGoat/login ()(password,username)`
  * Method: `POST`
  * Parameter: `JSESSIONID`
  * Attack: ``
  * Evidence: `JSESSIONID`
  * Other Info: `cookie:JSESSIONID`
* URL: http://localhost:8080/WebGoat/register.mvc
  * Node Name: `http://localhost:8080/WebGoat/register.mvc ()(agree,matchingPassword,password,username)`
  * Method: `POST`
  * Parameter: `JSESSIONID`
  * Attack: ``
  * Evidence: `JSESSIONID`
  * Other Info: `cookie:JSESSIONID`
* URL: http://localhost:8080/WebGoat/
  * Node Name: `http://localhost:8080/WebGoat/`
  * Method: `GET`
  * Parameter: `JSESSIONID`
  * Attack: ``
  * Evidence: `JSESSIONID`
  * Other Info: `cookie:JSESSIONID`
* URL: http://localhost:9090/WebWolf/
  * Node Name: `http://localhost:9090/WebWolf/`
  * Method: `GET`
  * Parameter: `WEBWOLFSESSION`
  * Attack: ``
  * Evidence: `WEBWOLFSESSION`
  * Other Info: `cookie:WEBWOLFSESSION`


Instances: 6

### Solution

This is an informational alert rather than a vulnerability and so there is nothing to fix.

### Reference


* [ https://www.zaproxy.org/docs/desktop/addons/authentication-helper/session-mgmt-id/ ](https://www.zaproxy.org/docs/desktop/addons/authentication-helper/session-mgmt-id/)



#### Source ID: 3


