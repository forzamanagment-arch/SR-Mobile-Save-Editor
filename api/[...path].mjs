import catalogHandler from "../netlify/functions/catalog.mjs";

// Vercel Web Standard handler. The existing catalog implementation is shared
// with the legacy Netlify entry point so validation and DBByte behavior stay identical.
export default {
  fetch(request) {
    return catalogHandler(request);
  },
};
