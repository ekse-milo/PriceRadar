const siteConfigs = require('./sites');

async function scrapePrice(url, page) {
  const site = Object.values(siteConfigs).find(cfg => cfg.match.test(url));
  if (!site) throw new Error('Unsupported website');

  return await site.scrape(page);
}

module.exports = { scrapePrice };