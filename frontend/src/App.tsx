import { Banner } from './components/Banner'
import { LoginForm } from './components/LoginForm'
import { RecommendationList } from './components/RecommendationList'
import { RequirementForm } from './components/RequirementForm'
import { useRecommendationFlow } from './hooks/useRecommendationFlow'

export default function App() {
  const flow = useRecommendationFlow()

  return (
    <main>
      <h1>AI Credit Card Recommender (Demo)</h1>
      <Banner />
      {!flow.signedIn ? (
        <LoginForm onSubmit={flow.signIn} busy={flow.status === 'signingIn'} message={flow.message} />
      ) : (
        <>
          <RequirementForm onSubmit={flow.recommend} busy={flow.status === 'loading'} />
          {flow.status === 'loading' && <p role="status">Loading recommendations...</p>}
          {flow.status === 'error' && flow.message && <p role="alert" className="error">{flow.message}</p>}
          {flow.status === 'signedOut' && flow.message && <p role="alert" className="error">{flow.message}</p>}
          {flow.status === 'done' && <RecommendationList results={flow.results} />}
        </>
      )}
    </main>
  )
}
