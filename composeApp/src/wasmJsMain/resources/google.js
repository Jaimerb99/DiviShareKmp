// Keeps what Google has answered for the app, and opens it. The code is good once and only with the ticket of this tab
sessionStorage.setItem("divishare-google-answer", location.search.slice(1));
location.replace("./");
