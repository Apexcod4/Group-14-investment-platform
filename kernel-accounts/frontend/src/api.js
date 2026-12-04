export async function api(path, options={}) {
 const headers={...options.headers};
 if(options.body) headers['Content-Type']='application/json';
 if(options.method && !['GET','HEAD'].includes(options.method)) {const csrf=await api('/auth/csrf');headers[csrf.headerName]=csrf.token;}
 let response;
 try{response=await fetch(`/api${path}`,{credentials:'same-origin',...options,headers,body:options.body?JSON.stringify(options.body):undefined});}
 catch{throw new Error('Cannot reach the backend. Start the server and try again.');}
 if(response.status===204)return null;
 const data=await response.json().catch(()=>({}));
 if(!response.ok){const e=new Error(data.message||'Request failed. Please try again.');e.status=response.status;if(e.status===401&&!path.startsWith('/auth/')&&path!=='/me')window.dispatchEvent(new Event('session-expired'));throw e;}
 return data;
}