curl -s 'https://www.screener.in/screens/3405008/liquid-large-cap-swing-candidates/' \
| pup 'a[href^="/company/"] attr{href}' \
| sed -nE 's#^/company/([^/]+)/.*#\1#p' \
| sort -u \
| sed 's/$/.NS/' \
| paste -sd, -

